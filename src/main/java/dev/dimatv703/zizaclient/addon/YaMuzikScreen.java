package dev.dimatv703.zizaclient.addon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import su.catlean.client.services.ThemeManager;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.render.font.FontRenderer;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Identifiers;
import java.awt.Desktop;
import java.net.URI;
import java.net.URL;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Standalone music application UI. */
public final class YaMuzikScreen extends Screen {
    private final Screen parent;
    private static final Identifier BACKGROUND_TEXTURE =
            Identifiers.computeIdentifier("catlean:textures/gui/yamuzik_background_runtime");
    private static boolean backgroundTextureLoaded;
    private static final Map<String, Identifier> COVER_TEXTURES = new ConcurrentHashMap<>();
    private static final Set<String> LOADING_COVERS = ConcurrentHashMap.newKeySet();
    private static final List<YandexMusicClient.Track> tracks = new ArrayList<>();
    private static String status = YandexMusicClient.isAuthorized()
            ? "Yandex Music account connected" : "Connect your account to access your library";
    private static int currentTrack = -1;
    private static int listOffset = 0;
    private static final Set<String> likedTrackIds = ConcurrentHashMap.newKeySet();
    private static boolean likeActionBusy = false;
    private static String activeTab = "Liked";
    private static boolean likesLoading = false;
    private static String savedSearchQuery = "";
    private String searchQuery = savedSearchQuery;
    private boolean searchFocused = false;
    private boolean draggingVolume = false;
    private int visibleRows = 5;
    private float uiScale = 0.78f;
    private float uiLeft;
    private float uiTop;
    private GuiGraphicsExtractor renderContext;
    private final List<TextCommand> pendingText = new ArrayList<>();

    public YaMuzikScreen(Screen parent) {
        super(Component.literal("Music"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        updateLayout();
        visibleRows = 5;
        if (activeTab.equals("Liked") && tracks.isEmpty() && !likesLoading) loadLikes();
    }

    private void updateLayout() {
        // Scale the entire composition proportionally to the actual GUI viewport.
        uiScale = Math.min(1.0f, Math.min((width - 32.0f) / 1000.0f, (height - 32.0f) / 640.0f));
        uiScale = Math.max(0.42f, uiScale);
        uiLeft = (width - 1000.0f * uiScale) / 2.0f;
        uiTop = (height - 640.0f * uiScale) / 2.0f;
    }

    private int panelLeft() { return 0; }
    private int panelTop() { return 0; }
    private int panelWidth() { return 1000; }
    private int panelHeight() { return 640; }

    private void login() {
        status = "Requesting authorization code...";
        YandexMusicClient.beginDeviceLogin(code -> Minecraft.getInstance().execute(() -> {
            status = "Code: " + code.userCode() + " · " + code.verificationUrl();
            try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI.create(code.verificationUrl())); }
            catch (Exception ignored) { }
        }), result -> Minecraft.getInstance().execute(() -> status = result));
    }

    private void search() {
        String query = searchQuery.trim();
        savedSearchQuery = query;
        searchFocused = false;
        if (query.isEmpty()) { status = "Enter a track or artist name"; return; }
        activeTab = "Search";
        runLoad(() -> YandexMusicClient.search(query));
    }

    private void loadLikes() {
        activeTab = "Liked";
        if (!likesLoading) {
            likesLoading = true;
            status = "Loading your library...";
            runLoad(YandexMusicClient::likedTracks);
        }
    }

    private void loadWave() {
        activeTab = "My Wave";
        status = "Connecting to My Wave...";
        runLoad(YandexMusicClient::myWave);
    }

    private void runLoad(java.util.concurrent.Callable<List<YandexMusicClient.Track>> task) {
        listOffset = 0;
        CompletableFuture.supplyAsync(() -> {
            try { return task.call(); } catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((loaded, error) -> Minecraft.getInstance().execute(() -> {
            likesLoading = false;
            if (error != null) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                status = "Could not load: " + cause.getMessage();
            } else {
                tracks.clear();
                tracks.addAll(loaded);
                if (activeTab.equals("Liked")) {
                    likedTrackIds.clear();
                    for (YandexMusicClient.Track track : loaded) likedTrackIds.add(track.trackId());
                }
                currentTrack = findCurrentTrack();
                listOffset = 0;
                status = loaded.isEmpty() ? "Your library is empty. Check your account or subscription."
                        : "Loaded tracks: " + tracks.size();
                if (activeTab.equals("My Wave") && !loaded.isEmpty()) play(0);
            }
        }));
    }

    private int findCurrentTrack() {
        YandexMusicClient.Track playing = YaMuzikState.getCurrent();
        if (playing == null) return -1;
        for (int i = 0; i < tracks.size(); i++)
            if (tracks.get(i).id().equals(playing.id())) return i;
        return -1;
    }

    private void play(int index) {
        if (index < 0 || index >= tracks.size()) return;
        currentTrack = index;
        if (index < listOffset || index >= listOffset + visibleRows)
            listOffset = (index / visibleRows) * visibleRows;
        YandexMusicClient.Track track = tracks.get(index);
        if (activeTab.equals("My Wave")) YandexMusicClient.markWaveTrackPlayed(track);
        status = "Loading: " + track.title();
        CompletableFuture.supplyAsync(() -> {
            try { return YandexMusicClient.streamUrl(track); }
            catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((url, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                status = "Audio error: " + cause.getMessage();
            } else {
                YaMuzikState.setCurrent(track);
                YaMuzikAudio.play(url, track.durationMs(),
                        () -> Minecraft.getInstance().execute(() -> status = ""),
                        () -> Minecraft.getInstance().execute(this::next),
                        message -> Minecraft.getInstance().execute(() -> status = message), 0L);
            }
        }));
    }

    private void next() {
        if (tracks.isEmpty()) return;
        int nextIndex = currentTrack < 0 ? 0 : currentTrack + 1;
        if (nextIndex < tracks.size()) { play(nextIndex); return; }
        if (activeTab.equals("My Wave")) { loadMoreWave(); return; }
        play(0);
    }

    private void previous() {
        if (tracks.isEmpty()) return;
        play(currentTrack <= 0 ? 0 : currentTrack - 1);
    }

    private void startWaveForCurrent() {
        YandexMusicClient.Track seed = YaMuzikState.getCurrent();
        if (seed == null && currentTrack >= 0 && currentTrack < tracks.size()) seed = tracks.get(currentTrack);
        if (seed == null) { status = "Сначала выбери трек"; return; }
        YandexMusicClient.Track selected = seed;
        activeTab = "My Wave";
        status = "Создаю волну по треку...";
        CompletableFuture.supplyAsync(() -> {
            try { return YandexMusicClient.waveForTrack(selected); }
            catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((loaded, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) status = "Не удалось создать волну: " + (error.getCause() == null ? error : error.getCause()).getMessage();
            else { tracks.clear(); tracks.addAll(loaded); currentTrack = -1; listOffset = 0; if (!loaded.isEmpty()) play(0); }
        }));
    }

    private void toggleLikeCurrent() {
        YandexMusicClient.Track track = YaMuzikState.getCurrent();
        if (track == null && currentTrack >= 0 && currentTrack < tracks.size()) track = tracks.get(currentTrack);
        if (track == null || likeActionBusy) { status = "Сначала выбери трек"; return; }
        YandexMusicClient.Track selected = track;
        boolean add = !likedTrackIds.contains(selected.trackId());
        likeActionBusy = true;
        status = add ? "Добавляю в понравившиеся..." : "Убираю из понравившихся...";
        CompletableFuture.runAsync(() -> {
            try { YandexMusicClient.setTrackLiked(selected, add); }
            catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((ignored, error) -> Minecraft.getInstance().execute(() -> {
            likeActionBusy = false;
            if (error != null) status = "Не удалось изменить лайк: " + (error.getCause() == null ? error : error.getCause()).getMessage();
            else {
                if (add) likedTrackIds.add(selected.trackId()); else likedTrackIds.remove(selected.trackId());
                status = add ? "Добавлено в понравившиеся" : "Удалено из понравившихся";
                if (!add && activeTab.equals("Liked")) tracks.removeIf(t -> t.trackId().equals(selected.trackId()));
            }
        }));
    }

    private void loadMoreWave() {
        status = "Finding the next mix...";
        CompletableFuture.supplyAsync(() -> {
            try { return YandexMusicClient.nextWaveBatch(); }
            catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((loaded, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                status = "My Wave error: " + cause.getMessage();
            } else if (loaded == null || loaded.isEmpty()) {
                status = "No new recommendations yet";
            } else {
                int firstNew = tracks.size();
                tracks.addAll(loaded);
                status = "New mix: " + loaded.size() + " tracks";
                play(firstNew);
            }
        }));
    }

    private void changePage(int direction) {
        int maxOffset = Math.max(0, ((tracks.size() - 1) / Math.max(1, visibleRows)) * Math.max(1, visibleRows));
        listOffset = Math.max(0, Math.min(maxOffset, listOffset + direction * Math.max(1, visibleRows)));
    }

    private void setVolumeFromMouse(int mx) {
        float volume = Math.max(0.0f, Math.min(1.0f, (mx - 60) / 138.0f));
        YaMuzikAudio.setVolume(volume);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (draggingVolume && event.button() == 0) {
            updateLayout();
            int mx = (int)((event.x() - uiLeft) / uiScale);
            setVolumeFromMouse(mx);
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && draggingVolume) {
            draggingVolume = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        updateLayout();
        int mx = (int)((mouseX - uiLeft) / uiScale);
        int my = (int)((mouseY - uiTop) / uiScale);
        if (inside(mx, my, 584, 202, 358, 210)) {
            int maxOffset = Math.max(0, tracks.size() - Math.max(1, visibleRows));
            listOffset = Math.max(0, Math.min(maxOffset, listOffset + (verticalAmount < 0 ? 1 : -1)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void togglePause() {
        YaMuzikAudio.togglePause();
        status = YaMuzikAudio.isPaused() ? "Paused" : "Playing";
    }

    private void fillRounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        for (int row = 0; row < h; row++) {
            double dy = row < r ? r - row - 0.5 : row >= h - r ? row - (h - r) + 0.5 : 0.0;
            int inset = dy == 0.0 ? 0 : Math.max(0, r - (int)Math.floor(Math.sqrt(Math.max(0.0, r * r - dy * dy))));
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, argb);
        }
    }

    private Color toned(Color source, int alpha) {
        return new Color(Math.min(255, (int)(source.getRed() * 0.34f + 12)),
                Math.min(255, (int)(source.getGreen() * 0.34f + 14)),
                Math.min(255, (int)(source.getBlue() * 0.34f + 20)), alpha);
    }

    private void drawPanel(GuiGraphicsExtractor g, float x, float y, float w, float h,
                           float radius, Color fill, Color outline) {
        // Flat translucent surface: no synthetic border, double stroke or bevel.
        int left = Math.round(x), top = Math.round(y);
        int width = Math.max(1, Math.round(w)), height = Math.max(1, Math.round(h));
        int alpha = Math.max(0, Math.min(155, fill.getAlpha()));
        Color surface = new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), alpha);
        fillRounded(g, left, top, width, height, Math.max(0, Math.round(radius)), surface.getRGB());
    }

    private void drawCover(GuiGraphicsExtractor g, String cover, int x, int y, int size) {
        if (cover == null || cover.isBlank()) {
            drawPanel(g, x, y, size, size, 8.0f,
                    toned(ThemeManager.INSTANCE.getColor2(), 100), ThemeManager.INSTANCE.getColor6());
            drawCenteredLabel(g, "♫", x + size / 2.0f, y + size / 2.0f, Color.WHITE);
            return;
        }
        String url = cover.startsWith("http://") || cover.startsWith("https://")
                ? cover : "https://" + cover.replaceFirst("^/+", "");
        Identifier texture = COVER_TEXTURES.get(url);
        if (texture == null) {
            if (LOADING_COVERS.add(url)) {
                CompletableFuture.runAsync(() -> {
                    try {
                        URI parsed = URI.create(url);
                        String host = parsed.getHost();
                        if (!"https".equalsIgnoreCase(parsed.getScheme()) || host == null
                                || !(host.equals("avatars.yandex.net") || host.endsWith(".yandex.net")))
                            throw new IllegalArgumentException("Untrusted cover URL");
                        BufferedImage decoded = ImageIO.read(new URL(url));
                        if (decoded == null || decoded.getWidth() < 1 || decoded.getHeight() < 1
                                || (long) decoded.getWidth() * decoded.getHeight() > 4194304L)
                            throw new IllegalArgumentException("Invalid cover image");
                        NativeImage nativeImage = new NativeImage(decoded.getWidth(), decoded.getHeight(), false);
                        for (int py = 0; py < decoded.getHeight(); py++)
                            for (int px = 0; px < decoded.getWidth(); px++)
                                nativeImage.setPixel(px, py, decoded.getRGB(px, py));
                        Minecraft.getInstance().execute(() -> {
                            try {
                                Identifier id = Identifiers.computeIdentifier(
                                        "catlean:textures/gui/yamuzik_cover_" + Integer.toHexString(url.hashCode()));
                                MinecraftHolder.getMinecraft().getTextureManager().register(id,
                                        (AbstractTexture) new DynamicTexture(() -> "yamuzik_cover", nativeImage));
                                COVER_TEXTURES.put(url, id);
                            } catch (Exception exception) {
                                nativeImage.close();
                            } finally {
                                LOADING_COVERS.remove(url);
                            }
                        });
                    } catch (Exception exception) {
                        LOADING_COVERS.remove(url);
                    }
                });
            }
            drawPanel(g, x, y, size, size, 8.0f,
                    toned(ThemeManager.INSTANCE.getColor2(), 100), ThemeManager.INSTANCE.getColor6());
            drawCenteredLabel(g, "♫", x + size / 2.0f, y + size / 2.0f, Color.WHITE);
            return;
        }
        g.blit(texture, x, y, x + size, y + size, 0.0F, 1.0F, 0.0F, 1.0F);
        // Keep the artwork clean: no frame around album covers.
    }

    private String fitText(String value, float maxWidth, FontRenderer font) {
        if (value == null || value.isEmpty()) return "";
        if (font.computeAmount(value) <= maxWidth) return value;
        String suffix = "…";
        int end = value.length();
        while (end > 0 && font.computeAmount(value.substring(0, end) + suffix) > maxWidth) end--;
        return end == 0 ? suffix : value.substring(0, end) + suffix;
    }

    private void drawLabel(GuiGraphicsExtractor g, String value, float x, float y, Color color) {
        Fonts.getFontRenderer10().render(g, value, x, y, color);
    }

    private void drawCenteredLabel(GuiGraphicsExtractor g, String value, float x, float y, Color color) {
        FontRenderer font = Fonts.getFontRenderer10();
        font.render(g, value, x - font.computeAmount(value) / 2.0f, y - 5.0f, color);
    }

    private void drawBrandLabel(GuiGraphicsExtractor g, String value, float x, float y, Color color) {
        drawLabel(g, value, x, y, color);
    }

    private void drawMainTitle(GuiGraphicsExtractor g, String value, float x, float y, Color color) {
        Fonts.getFontRenderer9().render(g, value, x, y, color);
    }

    private void drawStrongLabel(GuiGraphicsExtractor g, String value, float x, float y, Color color) {
        Fonts.getFontRenderer9().render(g, value, x, y, color);
    }

    private void drawScaledText(GuiGraphicsExtractor g, String value, float x, float y,
                                Color color, float scale, FontRenderer font) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale);
        font.render(g, value, 0.0f, 0.0f, color);
        g.pose().popMatrix();
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h,
                            String label, boolean active, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        Color fill = active ? toned(ThemeManager.INSTANCE.getColor2(), 125)
                : hover ? toned(ThemeManager.INSTANCE.getColor5(), 88) : toned(ThemeManager.INSTANCE.getColor4(), 58);
        Color outline = active ? ThemeManager.INSTANCE.getColor2().brighter()
                : ThemeManager.INSTANCE.getColor6();
        drawPanel(g, x, y, w, h, 8.0f, fill, new Color(0,0,0,0));
        FontRenderer buttonFont = Fonts.getFontRenderer9();
        buttonFont.render(g, label, x + (w - buttonFont.computeAmount(label)) / 2.0f,
                y + h / 2.0f - 5.0f, active ? Color.WHITE : ThemeManager.INSTANCE.getColor7());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Match CatLean's PanelScreen: submit the complete UI from the screen's
        // own extraction pass, using the exact GuiGraphicsExtractor that the
        // native ClickGUI components receive.
        renderOverlay(g, mouseX, mouseY, delta);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Match ClickGUI: wallpaper is confined to the centered menu bounds and
        // submitted in the background extraction pass, before every text/widget layer.
        updateLayout();
        if (!backgroundTextureLoaded) {
            try (InputStream input = YaMuzikScreen.class.getResourceAsStream(
                    "/assets/catlean/textures/gui/yamuzik_background.jpg")) {
                if (input == null) throw new IllegalStateException("YaMuzik background is missing");
                BufferedImage decoded = ImageIO.read(input);
                if (decoded == null) throw new IllegalStateException("Invalid YaMuzik background");
                int iw = decoded.getWidth(), ih = decoded.getHeight();
                if (iw <= 0 || ih <= 0 || (long) iw * ih > 16777216L)
                    throw new IllegalStateException("Invalid YaMuzik background dimensions");
                NativeImage nativeImage = new NativeImage(iw, ih, false);
                for (int py = 0; py < ih; py++)
                    for (int px = 0; px < iw; px++)
                        nativeImage.setPixel(px, py, decoded.getRGB(px, py));
                MinecraftHolder.getMinecraft().getTextureManager().register(BACKGROUND_TEXTURE,
                        (AbstractTexture) new DynamicTexture(() -> "yamuzik_background", nativeImage));
                backgroundTextureLoaded = true;
            } catch (Exception exception) {
                System.err.println("[YA MUZIK] Failed to load background: " + exception);
                // Keep the fallback dark background if the bundled image cannot be decoded.
                g.fill(0, 0, width, height, new Color(9, 10, 18).getRGB());
                return;
            }
        }
        float left = uiLeft + 22.0F * uiScale;
        float top = uiTop + 20.0F * uiScale;
        float right = uiLeft + 978.0F * uiScale;
        float bottom = uiTop + 620.0F * uiScale;
        g.blit(BACKGROUND_TEXTURE, Math.round(left), Math.round(top),
                Math.round(right), Math.round(bottom), 0.0F, 1.0F, 0.0F, 1.0F);
        // A subtle tint belongs to the image area only; all UI is extracted later.
    }

        public void renderOverlay(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        pendingText.clear();
        renderContext = g;
        updateLayout();
        g.pose().pushMatrix();
        g.pose().translate(uiLeft, uiTop);
        g.pose().scale(uiScale);
        mouseX = Math.round((mouseX - uiLeft) / uiScale);
        mouseY = Math.round((mouseY - uiTop) / uiScale);

        Color primary = new Color(249, 247, 255);
        Color secondary = new Color(177, 174, 193);
        Color accent = new Color(191, 132, 255);
        Color edge = new Color(255, 255, 255, 0);

        // A new player-first composition: slim navigation rail, large artwork
        // stage, queue column and a single anchored playback dock.
        // The photo is the main surface. Only the navigation rail gets a quiet
        // translucent tint; avoid stacking opaque cards over the wallpaper.
        drawPanel(g, 38, 36, 184, 568, 16.0f,
                new Color(8, 9, 17, 92), new Color(0,0,0,0));

        drawButton(g, 52, 164, 156, 42, "⌕   DISCOVER", activeTab.equals("Search"), mouseX, mouseY);
        drawButton(g, 52, 214, 156, 42, "♫   MY WAVE", activeTab.equals("My Wave"), mouseX, mouseY);
        drawButton(g, 52, 264, 156, 42, "♡   LIKED SONGS", activeTab.equals("Liked"), mouseX, mouseY);

        drawStrongLabel(g, "SOUND", 60, 370, primary);
        drawStrongLabel(g, Math.round(YaMuzikAudio.getVolume() * 100) + "%", 158, 370, accent);
        int volumeX = 60, volumeY = 393, volumeW = 138;
        fillRounded(g, volumeX, volumeY, volumeW, 8, 4, new Color(255,255,255,72).getRGB());
        int filledVolume = Math.round(volumeW * YaMuzikAudio.getVolume());
        if (filledVolume > 0) fillRounded(g, volumeX, volumeY, filledVolume, 8, 4, new Color(205,157,255,245).getRGB());
        int knobX = volumeX + filledVolume;
        fillRounded(g, knobX - 7, volumeY - 5, 14, 18, 7, new Color(248,242,255,245).getRGB());

        drawMainTitle(g, activeTab.equals("Search") ? "Discover music" :
                activeTab.equals("My Wave") ? "Your personal wave" : "Made for your mood", 252, 76, primary);
        drawButton(g, 820, 46, 132, 36, YandexMusicClient.isAuthorized() ? "ACCOUNT" : "CONNECT",
                false, mouseX, mouseY);

        drawPanel(g, 252, 104, 440, 50, 12.0f,
                new Color(8, 9, 17, 118), new Color(0,0,0,0));
        drawStrongLabel(g, "⌕", 270, 136, accent);
        String queryText = searchQuery.isEmpty() ? "Search music, artists, albums" : searchQuery;
        if (searchFocused) queryText += "  |";
        drawStrongLabel(g, fitText(queryText, 350, Fonts.getFontRenderer9()), 300, 136,
                searchQuery.isEmpty() ? secondary : primary);
        drawButton(g, 600, 111, 84, 36, "SEARCH", false, mouseX, mouseY);

        // Featured artwork stage — deliberately spacious, not another list card.
        drawPanel(g, 252, 170, 300, 310, 14.0f,
                new Color(8, 9, 17, 52), new Color(0,0,0,0));
        YandexMusicClient.Track playing = YaMuzikState.getCurrent();
        YandexMusicClient.Track featured = playing;
        if (featured == null && !tracks.isEmpty()) featured = tracks.get(Math.max(0, Math.min(currentTrack, tracks.size()-1)));
        drawCover(g, featured == null ? null : featured.cover(), 308, 188, 188);
        drawScaledText(g, fitText(featured == null ? "Choose your soundtrack" : featured.title(),
                190, Fonts.getFontRenderer9()), 270, 382, primary, 1.38f, Fonts.getFontRenderer9());
        drawScaledText(g, fitText(featured == null ? "Your music, your atmosphere" : featured.artists(),
                205, Fonts.getFontRenderer9()), 270, 407, secondary, 1.28f, Fonts.getFontRenderer9());
        boolean featuredLiked = featured != null && likedTrackIds.contains(featured.trackId());
        drawButton(g, 270, 438, 126, 32, featuredLiked ? "♥  LIKED" : "♡  LIKE",
                featuredLiked, mouseX, mouseY);
        drawButton(g, 408, 438, 126, 32, "WAVE FROM TRACK",
                activeTab.equals("My Wave"), mouseX, mouseY);

        // Queue / search results: five clearly separated rows with full-size thumbnails.
        drawPanel(g, 574, 170, 378, 310, 14.0f,
                new Color(8, 9, 17, 62), new Color(0,0,0,0));
        // Keep the queue header minimal: count only, with no "UP NEXT" title.
        drawStrongLabel(g, tracks.size() + " TRACKS", 850, 185, accent);
        visibleRows = 4;
        g.enableScissor(584, 202, 942, 410);
        for (int row = 0; row < visibleRows && listOffset + row < tracks.size(); row++) {
            int index = listOffset + row;
            YandexMusicClient.Track track = tracks.get(index);
            int ry = 204 + row * 49;
            boolean selected = index == currentTrack;
            boolean hover = mouseX >= 584 && mouseX <= 942 && mouseY >= ry && mouseY <= ry + 46;
            if (selected || hover) drawPanel(g, 584, ry, 358, 44, 11.0f,
                    selected ? new Color(111, 66, 153, 100) : new Color(255,255,255,20),
                    selected ? new Color(203, 151, 255, 105) : new Color(255,255,255,25));
            drawCover(g, track.cover(), 594, ry + 2, 38);
            FontRenderer rowFont = Fonts.getFontRenderer9();
            String rowTitle = fitText(track.title(), 238, rowFont);
            String rowArtist = fitText(track.artists(), 238, rowFont);
            float textCenterX = 773.0f;
            drawScaledText(g, rowTitle, textCenterX - rowFont.computeAmount(rowTitle) * 0.54f,
                    ry + 7, selected ? accent : primary, 1.08f, rowFont);
            drawScaledText(g, rowArtist, textCenterX - rowFont.computeAmount(rowArtist) * 0.50f,
                    ry + 25, secondary, 1.0f, rowFont);
            drawLabel(g, selected ? "●" : "›", 918, ry + 23, selected ? accent : secondary);
        }
        g.disableScissor();
        if (tracks.isEmpty()) {
            drawMainTitle(g, "Nothing here yet", 600, 270, primary);
        }
        int pageCount = Math.max(1, (tracks.size() + visibleRows - 1) / visibleRows);
        int page = Math.min(pageCount, listOffset / visibleRows + 1);
        drawButton(g, 698, 432, 44, 30, "‹", false, mouseX, mouseY);
        String pageLabel = page + " / " + pageCount;
        drawCenteredLabel(g, pageLabel, 763, 447, primary);
        drawButton(g, 784, 432, 44, 30, "›", false, mouseX, mouseY);

        // Full-width transport dock, detached from the content cards.
        drawPanel(g, 252, 496, 700, 96, 14.0f,
                new Color(8, 9, 17, 112), new Color(0,0,0,0));
        drawCover(g, playing == null ? null : playing.cover(), 268, 512, 64);
        drawScaledText(g, fitText(playing == null ? "No track selected" : playing.title(),
                235, Fonts.getFontRenderer9()), 346, 501, primary, 1.38f, Fonts.getFontRenderer9());
        drawScaledText(g, fitText(playing == null ? "Pick a track to begin" : playing.artists(),
                255, Fonts.getFontRenderer9()), 346, 522, secondary, 1.28f, Fonts.getFontRenderer9());
        long duration = playing == null ? 0L : playing.durationMs();
        long position = Math.min(duration, YaMuzikAudio.getPositionMs());
        int seekX = 346, seekY = 552, seekW = 330;
        fillRounded(g, seekX, seekY, seekW, 7, 3, new Color(255,255,255,78).getRGB());
        int seekFill = duration > 0 ? (int)(seekW * (position / (double)duration)) : 0;
        if (seekFill > 0) fillRounded(g, seekX, seekY, seekFill, 7, 3, accent.getRGB());
        if (duration > 0) fillRounded(g, seekX + seekFill - 5, seekY - 3, 10, 13, 5, new Color(250,245,255,250).getRGB());
        drawMainTitle(g, formatTime(position), seekX, 576, primary);
        drawMainTitle(g, formatTime(duration), seekX + seekW - Fonts.getFontRenderer9().computeAmount(formatTime(duration)), 576, primary);

        drawButton(g, 700, 516, 54, 48, "◀", false, mouseX, mouseY);
        drawButton(g, 763, 508, 92, 62, YaMuzikAudio.isPaused() ? "PLAY" : "PAUSE",
                true, mouseX, mouseY);
        drawButton(g, 864, 516, 54, 48, "▶", false, mouseX, mouseY);
        drawButton(g, 52, 530, 156, 42, "■   STOP", false, mouseX, mouseY);

        g.pose().popMatrix();
        renderContext = null;
    }

        public void renderTextOverlay() {
        GuiGraphicsExtractor g = renderContext;
        if (g == null) return;

        g.pose().pushMatrix();
        g.pose().translate(uiLeft, uiTop);
        g.pose().scale(uiScale);
        try {
            List<FontRenderer> usedFonts = new ArrayList<>();
            for (TextCommand command : pendingText) {
                if (command.centered) {
                    command.font.render(g.pose(), command.text, command.x, command.y, command.color);
                } else {
                    command.font.render2(g.pose(), command.text, command.x, command.y, command.color, false, 0);
                }
                if (!usedFonts.contains(command.font)) usedFonts.add(command.font);
            }

            // FontRenderer batches glyph meshes. Flush them now, after CatLean has
            // finished drawing the panels, rather than one frame later.
            for (FontRenderer font : usedFonts) font.update();
        } finally {
            g.pose().popMatrix();
            pendingText.clear();
            renderContext = null;
        }
    }

    private static final class TextCommand {
        private final FontRenderer font;
        private final String text;
        private final float x;
        private final float y;
        private final Color color;
        private final boolean centered;

        private TextCommand(FontRenderer font, String text, float x, float y, Color color, boolean centered) {
            this.font = font;
            this.text = text;
            this.x = x;
            this.y = y;
            this.color = color;
            this.centered = centered;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubleClick) {
        if (click.button() != 0) return super.mouseClicked(click, doubleClick);
        updateLayout();
        int mx = (int) ((click.x() - uiLeft) / uiScale);
        int my = (int) ((click.y() - uiTop) / uiScale);

        if (inside(mx, my, 820, 46, 132, 36)) { login(); return true; }
        if (inside(mx, my, 52, 164, 156, 42)) {
            activeTab = "Search"; status = "Search for a track or artist"; return true;
        }
        if (inside(mx, my, 52, 214, 156, 42)) { loadWave(); return true; }
        if (inside(mx, my, 52, 264, 156, 42)) { loadLikes(); return true; }
        if (inside(mx, my, 270, 438, 126, 32)) { toggleLikeCurrent(); return true; }
        if (inside(mx, my, 408, 438, 126, 32)) { startWaveForCurrent(); return true; }
        if (inside(mx, my, 60, 386, 138, 22)) {
            draggingVolume = true;
            setVolumeFromMouse(mx);
            return true;
        }
        if (inside(mx, my, 698, 432, 44, 30)) { changePage(-1); return true; }
        if (inside(mx, my, 784, 432, 44, 30)) { changePage(1); return true; }
        if (inside(mx, my, 600, 111, 84, 36)) { search(); return true; }
        if (inside(mx, my, 252, 104, 440, 50)) { searchFocused = true; return true; }
        if (inside(mx, my, 584, 204, 358, 196)) {
            int row = (my - 204) / 49;
            if (row >= 0 && row < visibleRows && listOffset + row < tracks.size()) play(listOffset + row);
            return true;
        }
        if (inside(mx, my, 346, 546, 330, 20)) {
            YandexMusicClient.Track playing = YaMuzikState.getCurrent();
            if (playing != null && playing.durationMs() > 0) {
                double fraction = Math.max(0.0, Math.min(1.0, (mx - 346) / 330.0));
                YaMuzikAudio.seekTo((long)(playing.durationMs() * fraction));
            }
            return true;
        }
        if (inside(mx, my, 52, 530, 156, 42)) {
            YaMuzikAudio.stop();
            YaMuzikState.clear();
            currentTrack = -1;
            status = "Playback stopped";
            return true;
        }
        if (inside(mx, my, 700, 516, 54, 48)) { previous(); return true; }
        if (inside(mx, my, 763, 508, 92, 62)) { togglePause(); return true; }
        if (inside(mx, my, 864, 516, 54, 48)) { next(); return true; }
        return super.mouseClicked(click, doubleClick);
    }

        private static String formatTime(long millis) {
        long seconds = Math.max(0L, millis / 1000L);
        return String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (searchFocused) {
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                search(); return true;
            }
            if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1); return true;
            }
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) { searchFocused = false; return true; }
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        if (event.key() == GLFW.GLFW_KEY_LEFT) { previous(); return true; }
        if (event.key() == GLFW.GLFW_KEY_RIGHT) { next(); return true; }
        if (event.key() == GLFW.GLFW_KEY_SPACE) { togglePause(); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (searchFocused) {
            String chars = event.codepointAsString();
            if (chars != null && !chars.isEmpty() && !Character.isISOControl(chars.charAt(0))
                    && searchQuery.length() < 100) searchQuery += chars;
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        savedSearchQuery = searchQuery;
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override public boolean isPauseScreen() { return false; }
}
