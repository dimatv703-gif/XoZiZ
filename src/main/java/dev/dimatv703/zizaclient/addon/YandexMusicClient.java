package dev.dimatv703.zizaclient.addon;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public final class YandexMusicClient {
    private static final String API = "https://api.music.yandex.net";
    private static final String OAUTH = "https://oauth.yandex.ru";
    // Public Yandex Music Android OAuth application credentials used by compatible clients.
    private static final String CLIENT_ID = "23cabbbdc6cd418abb4b39c32c41195d";
    private static final String CLIENT_SECRET = "53bc75238f0c4d08a118e51fe9203300";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private static final Gson GSON = new Gson();
    private static volatile String token = loadToken();
    private static volatile String uid;
    private static volatile String waveSessionId;
    private static volatile String waveBatchId;
    private static final java.util.concurrent.CopyOnWriteArrayList<String> waveQueue = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final Set<String> waveSeen = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private YandexMusicClient() {}

    public record Track(String id, String trackId, String title, String artists, String cover, long durationMs) {
        @Override public String toString() { return artists + " — " + title; }
    }
    public record DeviceCode(String userCode, String verificationUrl, int interval, int expiresIn) {}

    public static boolean isAuthorized() { return token != null && !token.isBlank(); }

    public static void beginDeviceLogin(Consumer<DeviceCode> onCode, Consumer<String> onResult) {
        CompletableFuture.runAsync(() -> {
            try {
                String deviceId = UUID.randomUUID().toString();
                String body = form(Map.of("client_id", CLIENT_ID, "device_id", deviceId,
                        "device_name", "zizaClient YaMuzik", "scope", "login:info music:content"));
                JsonObject result = requestJson(OAUTH + "/device/code", body, false);
                String deviceCode = result.get("device_code").getAsString();
                DeviceCode code = new DeviceCode(result.get("user_code").getAsString(),
                        result.has("verification_url") ? result.get("verification_url").getAsString() : "https://oauth.yandex.ru/device",
                        result.has("interval") ? result.get("interval").getAsInt() : 5,
                        result.has("expires_in") ? result.get("expires_in").getAsInt() : 300);
                onCode.accept(code);
                long deadline = System.currentTimeMillis() + code.expiresIn() * 1000L;
                while (System.currentTimeMillis() < deadline) {
                    Thread.sleep(Math.max(2, code.interval()) * 1000L);
                    String poll = form(Map.of("grant_type", "device_code", "code", deviceCode,
                            "client_id", CLIENT_ID, "client_secret", CLIENT_SECRET));
                    JsonObject response = requestJson(OAUTH + "/token", poll, false);
                    if (response.has("access_token")) {
                        token = response.get("access_token").getAsString();
                        saveToken(token);
                        onResult.accept("Авторизация Яндекс Музыки выполнена.");
                        return;
                    }
                    String error = response.has("error") ? response.get("error").getAsString() : "";
                    if (!error.equals("authorization_pending") && !error.equals("slow_down")) {
                        throw new IOException("OAuth: " + error);
                    }
                }
                onResult.accept("Код авторизации истёк. Запусти вход ещё раз.");
            } catch (Exception e) {
                onResult.accept("Ошибка входа: " + safeMessage(e));
            }
        });
    }

    public static List<Track> search(String query) throws Exception {
        JsonObject root = get("/search?type=track&page=0&text=" + enc(query));
        JsonObject tracks = root.getAsJsonObject("tracks");
        return parseTrackArray(tracks == null ? null : tracks.getAsJsonArray("results"));
    }

    public static List<Track> likedTracks() throws Exception {
        JsonObject library = get("/users/" + enc(currentUid()) + "/likes/tracks?if-modified-since-revision=0")
                .getAsJsonObject("library");
        if (library == null || !library.has("tracks") || !library.get("tracks").isJsonArray()) return List.of();
        JsonArray shorts = library.getAsJsonArray("tracks");
        List<String> ids = new ArrayList<>();
        for (JsonElement element : shorts) {
            if (!element.isJsonObject()) continue;
            JsonObject item = element.getAsJsonObject();
            String id = str(item, "id");
            String albumId = str(item, "albumId");
            if (!id.isBlank()) ids.add(albumId.isBlank() ? id : id + ":" + albumId);
        }
        List<Track> fetched = fetchFullTracks(ids);

        // POST /tracks does not guarantee that its response has the same order
        // as the requested IDs. Restore the exact order supplied by the library.
        Map<String, Track> byTrackId = new HashMap<>();
        Map<String, Track> byId = new HashMap<>();
        for (Track track : fetched) {
            if (track.trackId() != null) byTrackId.put(track.trackId(), track);
            byId.put(track.id(), track);
        }

        List<Track> ordered = new ArrayList<>(ids.size());
        Set<String> added = new HashSet<>();
        for (String requestedId : ids) {
            Track track = byTrackId.get(requestedId);
            if (track == null) {
                String plainId = requestedId.contains(":")
                        ? requestedId.substring(0, requestedId.indexOf(':'))
                        : requestedId;
                track = byId.get(plainId);
            }
            if (track != null && added.add(track.trackId())) ordered.add(track);
        }
        return ordered;
    }

    public static void setTrackLiked(Track track, boolean liked) throws Exception {
        if (track == null) throw new IOException("Трек не выбран.");
        String endpoint = liked ? "/add" : "/remove";
        String body = form(Map.of("trackId", track.trackId()));
        requestJson(API + "/users/" + enc(currentUid()) + "/likes/tracks" + endpoint, body, true);
    }

    public static List<Track> waveForTrack(Track track) throws Exception {
        if (track == null) throw new IOException("Трек не выбран.");
        JsonObject body = new JsonObject();
        JsonArray seeds = new JsonArray();
        seeds.add("track:" + track.trackId());
        body.add("seeds", seeds);
        body.add("queue", new JsonArray());
        body.addProperty("includeTracksInResponse", true);
        JsonObject session = postApiJson("/rotor/session/new", body);
        waveSessionId = str(session, "radioSessionId");
        waveBatchId = str(session, "batchId");
        waveQueue.clear();
        waveSeen.clear();
        if (waveSessionId.isBlank()) throw new IOException("Яндекс не создал волну по этому треку.");
        markWaveTrackPlayed(track);
        return uniqueWaveTracks(parseWaveSequence(session.getAsJsonArray("sequence")));
    }

    public static List<Track> myWave() throws Exception {
        JsonObject body = new JsonObject();
        JsonArray seeds = new JsonArray();
        seeds.add("user:onyourwave");
        body.add("seeds", seeds);
        body.add("queue", new JsonArray());
        body.addProperty("includeTracksInResponse", true);
        JsonObject session = postApiJson("/rotor/session/new", body);
        waveSessionId = str(session, "radioSessionId");
        waveBatchId = str(session, "batchId");
        waveQueue.clear();
        waveSeen.clear();
        if (waveSessionId.isBlank()) throw new IOException("Яндекс не создал сессию «Моя волна».");
        return uniqueWaveTracks(parseWaveSequence(session.getAsJsonArray("sequence")));
    }

    public static List<Track> nextWaveBatch() throws Exception {
        if (waveSessionId == null || waveSessionId.isBlank()) return myWave();
        JsonObject body = new JsonObject();
        JsonArray queue = new JsonArray();
        for (String id : waveQueue) queue.add(id);
        body.add("queue", queue);
        JsonObject batch = postApiJson("/rotor/session/" + enc(waveSessionId) + "/tracks", body);
        if (batch.has("batchId")) waveBatchId = str(batch, "batchId");
        return uniqueWaveTracks(parseWaveSequence(batch.getAsJsonArray("sequence")));
    }

    public static void markWaveTrackPlayed(Track track) {
        if (track == null || track.trackId() == null || track.trackId().isBlank()) return;
        if (!waveQueue.contains(track.trackId())) waveQueue.add(track.trackId());
        waveSeen.add(track.trackId());
    }

    private static List<Track> uniqueWaveTracks(List<Track> candidates) {
        List<Track> unique = new ArrayList<>();
        for (Track track : candidates) {
            if (track != null && track.trackId() != null && !track.trackId().isBlank()
                    && waveSeen.add(track.trackId())) unique.add(track);
        }
        return unique;
    }

    private static List<Track> parseWaveSequence(JsonArray sequence) {
        if (sequence == null) return List.of();
        List<Track> out = new ArrayList<>();
        for (JsonElement element : sequence) {
            if (!element.isJsonObject()) continue;
            JsonObject item = element.getAsJsonObject();
            JsonObject track = item.has("track") && item.get("track").isJsonObject()
                    ? item.getAsJsonObject("track") : null;
            Track parsed = parseTrack(track);
            if (parsed != null) out.add(parsed);
        }
        return out;
    }

    private static JsonObject postApiJson(String path, JsonObject body) throws Exception {
        if (!isAuthorized()) throw new IOException("Сначала войди в аккаунт Яндекс Музыки.");
        HttpRequest request = HttpRequest.newBuilder(URI.create(API + path))
                .timeout(Duration.ofSeconds(25)).header("Authorization", "OAuth " + token)
                .header("X-Yandex-Music-Client", "YandexMusicAndroid/24023621")
                .header("User-Agent", "Yandex-Music-API")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body))).build();
        String response = HTTP.send(request, HttpResponse.BodyHandlers.ofString()).body();
        JsonObject wrapper = JsonParser.parseString(response).getAsJsonObject();
        if (wrapper.has("error") && !wrapper.get("error").isJsonNull())
            throw new IOException(wrapper.get("error").toString());
        JsonObject result = wrapper.getAsJsonObject("result");
        if (result == null) throw new IOException("Яндекс вернул пустой ответ радио.");
        return result;
    }

    private static List<Track> fetchFullTracks(List<String> ids) throws Exception {
        if (ids.isEmpty()) return List.of();
        List<Track> out = new ArrayList<>();
        for (int from = 0; from < ids.size(); from += 50) {
            List<String> batch = ids.subList(from, Math.min(ids.size(), from + 50));
            StringJoiner fields = new StringJoiner("&");
            for (String id : batch) fields.add(enc("track-ids") + "=" + enc(id));
            fields.add(enc("with-positions") + "=true");
            String body = fields.toString();
            HttpRequest request = HttpRequest.newBuilder(URI.create(API + "/tracks"))
                    .timeout(Duration.ofSeconds(25)).header("Authorization", "OAuth " + token)
                    .header("X-Yandex-Music-Client", "YandexMusicAndroid/24023621")
                    .header("User-Agent", "Yandex-Music-API")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            String response = HTTP.send(request, HttpResponse.BodyHandlers.ofString()).body();
            JsonObject wrapper = JsonParser.parseString(response).getAsJsonObject();
            JsonArray tracks = wrapper.has("result") && wrapper.get("result").isJsonArray()
                    ? wrapper.getAsJsonArray("result") : null;
            if (tracks == null) throw new IOException("Яндекс не вернул список треков из медиатеки.");
            for (JsonElement element : tracks) {
                if (element.isJsonObject()) {
                    Track parsed = parseTrack(element.getAsJsonObject());
                    if (parsed != null) out.add(parsed);
                }
            }
        }
        return out;
    }

    private static String currentUid() throws Exception {
        ensureUid();
        return uid;
    }

    public static String streamUrl(Track track) throws Exception {
        // Yandex's download-info endpoint expects the plain track ID. The
        // id:albumId form is only used by library/list endpoints.
        JsonArray variants = getArray("/tracks/" + enc(track.id()) + "/download-info");
        if (variants == null) throw new IOException("Сервис не вернул варианты аудио.");
        JsonObject best = null;
        for (JsonElement el : variants) {
            if (!el.isJsonObject()) continue;
            JsonObject v = el.getAsJsonObject();
            if (!"mp3".equalsIgnoreCase(str(v, "codec"))) continue;
            if (best == null
                    || (bool(best, "preview") && !bool(v, "preview"))
                    || (bool(best, "preview") == bool(v, "preview")
                        && integer(v, "bitrateInKbps") > integer(best, "bitrateInKbps"))) best = v;
        }
        if (best == null) throw new IOException("Яндекс не предоставил MP3 для этого трека.");
        String downloadInfoUrl = str(best, "downloadInfoUrl");
        if (downloadInfoUrl.isBlank()) throw new IOException("Яндекс не вернул адрес аудиофайла.");
        String manifestUrl = downloadInfoUrl + (downloadInfoUrl.contains("?") ? "&" : "?") + "format=json";
        HttpRequest req = HttpRequest.newBuilder(URI.create(manifestUrl))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Yandex-Music-API")
                .header("Accept", "application/json")
                .GET().build();
        HttpResponse<String> response = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("Не удалось получить манифест аудио: HTTP " + response.statusCode());
        JsonObject info;
        try {
            info = JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (RuntimeException malformed) {
            throw new IOException("Яндекс вернул некорректный манифест аудио.", malformed);
        }
        String host = str(info, "host");
        String path = str(info, "path");
        String timestamp = str(info, "ts");
        String salt = str(info, "s");
        if (host.isBlank() || !path.startsWith("/") || !timestamp.matches("[0-9a-fA-F]{1,32}") || salt.isBlank()) {
            throw new IOException("Яндекс вернул неполные данные аудиопотока.");
        }
        String sign = md5("XGRlBW9FXlekgbPrRHuSiA" + path.substring(1) + salt);
        return "https://" + host + "/get-mp3/" + sign + "/" + timestamp + path;
    }

    private static JsonObject get(String path) throws Exception {
        if (!isAuthorized()) throw new IOException("Сначала войди в аккаунт Яндекс Музыки.");
        HttpRequest request = HttpRequest.newBuilder(URI.create(API + path))
                .timeout(Duration.ofSeconds(25)).header("Authorization", "OAuth " + token)
                .header("X-Yandex-Music-Client", "YandexMusicAndroid/24023621")
                .header("User-Agent", "Yandex-Music-API")
                .GET().build();
        JsonObject root = JsonParser.parseString(HTTP.send(request, HttpResponse.BodyHandlers.ofString()).body()).getAsJsonObject();
        if (root.has("error") && !root.get("error").isJsonNull()) throw new IOException(root.get("error").toString());
        JsonObject result = root.getAsJsonObject("result");
        if (result == null) throw new IOException("Пустой ответ Яндекс Музыки.");
        return result;
    }

    private static JsonArray getArray(String path) throws Exception {
        if (!isAuthorized()) throw new IOException("Сначала войди в аккаунт Яндекс Музыки.");
        HttpRequest request = HttpRequest.newBuilder(URI.create(API + path))
                .timeout(Duration.ofSeconds(25)).header("Authorization", "OAuth " + token)
                .header("X-Yandex-Music-Client", "YandexMusicAndroid/24023621")
                .header("User-Agent", "Yandex-Music-API")
                .GET().build();
        JsonObject wrapper = JsonParser.parseString(HTTP.send(request, HttpResponse.BodyHandlers.ofString()).body()).getAsJsonObject();
        if (wrapper.has("error") && !wrapper.get("error").isJsonNull())
            throw new IOException(wrapper.get("error").toString());
        JsonArray result = wrapper.has("result") && wrapper.get("result").isJsonArray()
                ? wrapper.getAsJsonArray("result") : null;
        if (result == null) throw new IOException("Яндекс не вернул варианты аудио.");
        return result;
    }

    private static JsonObject requestJson(String url, String body, boolean auth) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (auth && isAuthorized()) builder.header("Authorization", "OAuth " + token);
        String response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString()).body();
        return JsonParser.parseString(response).getAsJsonObject();
    }

    private static void ensureUid() throws Exception {
        if (uid != null) return;
        JsonObject account = get("/account/status").getAsJsonObject("account");
        if (account == null || !account.has("uid")) throw new IOException("Не удалось определить ID аккаунта.");
        uid = account.get("uid").getAsString();
    }

    private static List<Track> parseTrackArray(JsonArray array) {
        if (array == null) return List.of();
        List<Track> result = new ArrayList<>();
        for (JsonElement el : array) {
            if (el.isJsonObject()) {
                Track track = parseTrack(el.getAsJsonObject());
                if (track != null) result.add(track);
            }
        }
        return result;
    }

    private static Track parseTrack(JsonObject obj) {
        if (obj == null || !obj.has("id")) return null;
        String id = obj.get("id").getAsString();
        String title = str(obj, "title");
        StringBuilder artists = new StringBuilder();
        JsonArray names = obj.getAsJsonArray("artists");
        if (names != null) for (JsonElement el : names) {
            if (artists.length() > 0) artists.append(", ");
            artists.append(str(el.getAsJsonObject(), "name"));
        }
        String cover = str(obj, "coverUri");
        if (cover.isBlank()) cover = str(obj, "ogImage");
        JsonArray albums = obj.getAsJsonArray("albums");
        if (albums != null && !albums.isEmpty()) {
            JsonObject album = albums.get(0).getAsJsonObject();
            String albumCover = str(album, "coverUri");
            if (albumCover.isBlank()) albumCover = str(album, "ogImage");
            if (!albumCover.isBlank()) cover = albumCover;
        }
        if (!cover.isBlank()) {
            cover = cover.replace("%%", "1000x1000");
        } else if (albums != null && !albums.isEmpty()) {
            String albumId = str(albums.get(0).getAsJsonObject(), "id");
            if (!albumId.isBlank()) {
                cover = "https://avatars.yandex.net/get-music-content/album/"
                        + albumId + "/400x400";
            }
        }
        String trackId = id;
        if (albums != null && !albums.isEmpty()) {
            String albumId = str(albums.get(0).getAsJsonObject(), "id");
            if (!albumId.isBlank()) trackId = id + ":" + albumId;
        }
        long duration = obj.has("durationMs") ? obj.get("durationMs").getAsLong() : 0L;
        return new Track(id, trackId, title, artists.toString(), cover, duration);
    }

    private static String loadToken() {
        try {
            Path path = tokenPath();
            return Files.exists(path) ? Files.readString(path, StandardCharsets.UTF_8).trim() : null;
        } catch (Exception ignored) { return null; }
    }
    private static void saveToken(String value) throws IOException {
        Path path = tokenPath();
        Files.createDirectories(path.getParent());
        Files.writeString(path, value, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        try { Files.setPosixFilePermissions(path, Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_READ, java.nio.file.attribute.PosixFilePermission.OWNER_WRITE)); }
        catch (UnsupportedOperationException ignored) {}
    }
    private static Path tokenPath() { return FabricLoader.getInstance().getConfigDir().resolve("zizaclient").resolve("yamuzik.token"); }
    private static String form(Map<String,String> values) {
        StringJoiner join = new StringJoiner("&");
        values.forEach((k,v) -> join.add(enc(k) + "=" + enc(v)));
        return join.toString();
    }
    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
    private static String str(JsonObject o, String key) { return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : ""; }
    private static int integer(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsInt() : 0; }
    private static boolean bool(JsonObject o, String key) { return o.has(key) && o.get(key).getAsBoolean(); }
    private static String xmlValue(String xml, String tag) throws IOException {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("<" + tag + ">(.*?)</" + tag + ">").matcher(xml);
        if (!m.find()) throw new IOException("Не удалось получить ссылку на аудио.");
        return m.group(1);
    }
    private static String md5(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("MD5").digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder out = new StringBuilder();
        for (byte b : digest) out.append(String.format("%02x", b));
        return out.toString();
    }
    private static String safeMessage(Exception e) {
        String message = e.getMessage();
        return message == null ? e.getClass().getSimpleName() : message.replaceAll("(?i)(access_token|token)=?[^&\\s]+", "$1=[hidden]");
    }
}
