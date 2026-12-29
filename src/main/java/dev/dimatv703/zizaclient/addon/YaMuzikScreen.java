package dev.dimatv703.zizaclient.addon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Standalone zizaClient-styled music application UI; deliberately uses no vanilla widgets. */
public final class YaMuzikScreen extends Screen {
    private final Screen parent;
    private static final List<YandexMusicClient.Track> tracks = new ArrayList<>();
    private static String status = YandexMusicClient.isAuthorized()
            ? "Аккаунт Яндекс Музыки подключён" : "Подключи аккаунт, чтобы открыть медиатеку";
    private static int currentTrack = -1;
    private static int listOffset = 0;
    private static String activeTab = "Лайкнутые";
    private static boolean likesLoading = false;
    private static String savedSearchQuery = "";
    private String searchQuery = savedSearchQuery;
    private boolean searchFocused = false;
    private int visibleRows = 7;

    public YaMuzikScreen(Screen parent) {
        super(Component.literal("zizaClient YaMuzik"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        visibleRows = Math.max(3, Math.min(8, (height - 210) / 34));
        if (activeTab.equals("Лайкнутые") && tracks.isEmpty() && !likesLoading) loadLikes();
    }

    private int panelLeft() { return Math.max(18, (width - 760) / 2); }
    private int panelTop() { return Math.max(18, (height - 500) / 2); }
    private int panelWidth() { return Math.min(760, width - 36); }
    private int panelHeight() { return Math.min(500, height - 36); }

    private void login() {
        status = "Запрашиваю код авторизации...";
        YandexMusicClient.beginDeviceLogin(code -> Minecraft.getInstance().execute(() -> {
            status = "Код: " + code.userCode() + " · " + code.verificationUrl();
            try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI.create(code.verificationUrl())); }
            catch (Exception ignored) { }
        }), result -> Minecraft.getInstance().execute(() -> status = result));
    }

    private void search() {
        String query = searchQuery.trim();
        savedSearchQuery = query;
        searchFocused = false;
        if (query.isEmpty()) { status = "Введи название трека или исполнителя"; return; }
        activeTab = "Поиск";
        runLoad(() -> YandexMusicClient.search(query));
    }

    private void loadLikes() {
        activeTab = "Лайкнутые";
        if (!likesLoading) {
            likesLoading = true;
            status = "Загружаю твою медиатеку...";
            runLoad(YandexMusicClient::likedTracks);
        }
    }

    private void loadWave() {
        activeTab = "Моя волна";
        status = "Подключаюсь к Моей волне...";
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
                status = "Не удалось загрузить: " + cause.getMessage();
            } else {
                tracks.clear();
                tracks.addAll(loaded);
                currentTrack = findCurrentTrack();
                listOffset = 0;
                status = loaded.isEmpty() ? "Список пуст — проверь аккаунт или подписку"
                        : "Загружено треков: " + tracks.size();
                if (activeTab.equals("Моя волна") && !loaded.isEmpty()) play(0);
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
        if (activeTab.equals("Моя волна")) YandexMusicClient.markWaveTrackPlayed(track);
        status = "Загружаю: " + track.title();
        CompletableFuture.supplyAsync(() -> {
            try { return YandexMusicClient.streamUrl(track); }
            catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((url, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                status = "Ошибка аудио: " + cause.getMessage();
            } else {
                YaMuzikState.setCurrent(track);
                YaMuzikAudio.play(url,
                        () -> Minecraft.getInstance().execute(() -> status = "Сейчас играет: " + track.title()),
                        () -> Minecraft.getInstance().execute(this::next),
                        message -> Minecraft.getInstance().execute(() -> status = message));
            }
        }));
    }

    private void next() {
        if (tracks.isEmpty()) return;
        int nextIndex = currentTrack < 0 ? 0 : currentTrack + 1;
        if (nextIndex < tracks.size()) { play(nextIndex); return; }
        if (activeTab.equals("Моя волна")) { loadMoreWave(); return; }
        play(0);
    }

    private void previous() {
        if (tracks.isEmpty()) return;
        play(currentTrack <= 0 ? 0 : currentTrack - 1);
    }

    private void loadMoreWave() {
        status = "Подбираю следующую партию...";
        CompletableFuture.supplyAsync(() -> {
            try { return YandexMusicClient.nextWaveBatch(); }
            catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((loaded, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                status = "Ошибка Моей волны: " + cause.getMessage();
            } else if (loaded == null || loaded.isEmpty()) {
                status = "Новых рекомендаций пока нет";
            } else {
                int firstNew = tracks.size();
                tracks.addAll(loaded);
                status = "Новая подборка: " + loaded.size() + " треков";
                play(firstNew);
            }
        }));
    }

    private void togglePause() {
        YaMuzikAudio.togglePause();
        status = YaMuzikAudio.isPaused() ? "Пауза" : "Воспроизведение";
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h,
                            String label, boolean active, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg = active ? 0xFF6546A8 : hover ? 0xFF303B52 : 0xFF202A3B;
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w, y + 1, active ? 0xFFB69CFF : 0xFF3D4B63);
        g.centeredText(font, Component.literal(label), x + w / 2, y + (h - 8) / 2,
                active ? 0xFFFFFFFF : 0xFFD7DCEC);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = panelLeft(), y = panelTop(), w = panelWidth(), h = panelHeight();
        g.fill(0, 0, width, height, 0xC9080B12);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF080B12);
        g.fill(x, y, x + w, y + h, 0xFF111827);
        g.fill(x, y, x + w, y + 72, 0xFF1B2638);
        g.fill(x, y, x + 4, y + h, 0xFF9B75F5);
        g.fill(x + 20, y + 70, x + w - 20, y + 71, 0xFF344258);

        g.centeredText(font, Component.literal("zizaClient"), x + 82, y + 18, 0xFFBDA5FF);
        g.centeredText(font, Component.literal("YA.MUZIK"), x + 82, y + 37, 0xFFFFFFFF);
        g.centeredText(font, Component.literal("MUSIC PLAYER"), x + 82, y + 51, 0xFF8794AA);

        int tabY = y + 84;
        drawButton(g, x + 20, tabY, 118, 28, "Поиск", activeTab.equals("Поиск"), mouseX, mouseY);
        drawButton(g, x + 146, tabY, 118, 28, "Моя волна", activeTab.equals("Моя волна"), mouseX, mouseY);
        drawButton(g, x + 272, tabY, 118, 28, "♥ Лайкнутые", activeTab.equals("Лайкнутые"), mouseX, mouseY);
        drawButton(g, x + w - 154, y + 18, 132, 30, "АККАУНТ / ВХОД", false, mouseX, mouseY);

        int searchY = y + 124;
        g.fill(x + 20, searchY, x + w - 112, searchY + 32, searchFocused ? 0xFF29364B : 0xFF1B2638);
        g.fill(x + 20, searchY, x + w - 112, searchY + 1, searchFocused ? 0xFFB69CFF : 0xFF3B4A61);
        String shownQuery = searchQuery.isEmpty() ? "Поиск по трекам и исполнителям..." : searchQuery;
        g.centeredText(font, Component.literal(shownQuery), x + (w - 112) / 2, searchY + 12,
                searchQuery.isEmpty() ? 0xFF7F8BA0 : 0xFFE6EAF2);
        drawButton(g, x + w - 102, searchY, 82, 32, "НАЙТИ", false, mouseX, mouseY);

        int listTop = y + 170;
        int rowHeight = 34;
        int listBottom = y + h - 116;
        g.fill(x + 20, listTop, x + w - 20, listBottom, 0xFF0D1420);
        g.centeredText(font, Component.literal(activeTab.toUpperCase() + "  ·  " + tracks.size() + " ТРЕКОВ"),
                x + w / 2, listTop - 14, 0xFFBDA5FF);
        int rows = Math.min(visibleRows, Math.max(0, (listBottom - listTop - 8) / rowHeight));
        for (int row = 0; row < rows && listOffset + row < tracks.size(); row++) {
            int index = listOffset + row;
            YandexMusicClient.Track track = tracks.get(index);
            int ry = listTop + 5 + row * rowHeight;
            boolean hover = mouseX >= x + 28 && mouseX <= x + w - 28 && mouseY >= ry && mouseY <= ry + 30;
            g.fill(x + 26, ry, x + w - 26, ry + 30,
                    index == currentTrack ? 0xFF392D59 : hover ? 0xFF202C40 : 0xFF172131);
            g.fill(x + 26, ry, x + 29, ry + 30, index == currentTrack ? 0xFFB69CFF : 0xFF344258);
            String title = track.title();
            String artist = track.artists();
            g.centeredText(font, Component.literal(title), x + w / 2, ry + 4, 0xFFF0F2F8);
            g.centeredText(font, Component.literal(artist), x + w / 2, ry + 17, 0xFF9AA8BD);
        }
        if (tracks.isEmpty()) {
            g.centeredText(font, Component.literal(status), x + w / 2, listTop + 34, 0xFF9AA8BD);
        }

        int bottom = y + h - 92;
        g.fill(x + 20, bottom, x + w - 20, bottom + 1, 0xFF344258);
        YandexMusicClient.Track playing = YaMuzikState.getCurrent();
        String now = playing == null ? "Ничего не воспроизводится"
                : playing.artists() + " — " + playing.title();
        if (now.length() > 64) now = now.substring(0, 61) + "...";
        g.centeredText(font, Component.literal(now), x + w / 2, bottom + 12, 0xFFE4D9FF);
        drawButton(g, x + w / 2 - 108, bottom + 34, 42, 30, "◀", false, mouseX, mouseY);
        drawButton(g, x + w / 2 - 58, bottom + 34, 116, 30,
                YaMuzikAudio.isPaused() ? "▶  PLAY" : "Ⅱ  PAUSE", false, mouseX, mouseY);
        drawButton(g, x + w / 2 + 66, bottom + 34, 42, 30, "▶", false, mouseX, mouseY);
        drawButton(g, x + w - 100, bottom + 34, 80, 30, "ЗАКРЫТЬ", false, mouseX, mouseY);
        g.centeredText(font, Component.literal("ГРОМКОСТЬ  " +
                Math.round(YaMuzikAudio.getVolume() * 100) + "%"), x + 78, bottom + 45, 0xFFBDA5FF);
        g.centeredText(font, Component.literal(status), x + w / 2, y + h - 12, 0xFF7F8BA0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubleClick) {
        if (click.button() != 0) return super.mouseClicked(click, doubleClick);
        int mx = (int) click.x(), my = (int) click.y();
        int x = panelLeft(), y = panelTop(), w = panelWidth(), h = panelHeight();
        int tabY = y + 84, searchY = y + 124;
        int bottom = y + h - 92;
        int listTop = y + 170, listBottom = y + h - 116;
        if (inside(mx, my, x + w - 154, y + 18, 132, 30)) { login(); return true; }
        if (inside(mx, my, x + 20, tabY, 118, 28)) { activeTab = "Поиск"; status = "Введи запрос и нажми «Найти»"; return true; }
        if (inside(mx, my, x + 146, tabY, 118, 28)) { loadWave(); return true; }
        if (inside(mx, my, x + 272, tabY, 118, 28)) { loadLikes(); return true; }
        if (inside(mx, my, x + 20, searchY, w - 132, 32)) { searchFocused = true; return true; }
        if (inside(mx, my, x + w - 102, searchY, 82, 32)) { search(); return true; }
        if (inside(mx, my, x + 26, listTop, w - 52, listBottom - listTop)) {
            int row = (my - listTop - 5) / 34;
            if (row >= 0 && row < visibleRows) play(listOffset + row);
            return true;
        }
        if (inside(mx, my, x + w / 2 - 108, bottom + 34, 42, 30)) { previous(); return true; }
        if (inside(mx, my, x + w / 2 - 58, bottom + 34, 116, 30)) { togglePause(); return true; }
        if (inside(mx, my, x + w / 2 + 66, bottom + 34, 42, 30)) { next(); return true; }
        if (inside(mx, my, x + w - 100, bottom + 34, 80, 30)) { onClose(); return true; }
        if (inside(mx, my, x + 20, y + h - 116, 100, 24)) {
            YaMuzikAudio.setVolume(YaMuzikAudio.getVolume() - 0.1f); return true;
        }
        if (inside(mx, my, x + 122, y + h - 116, 100, 24)) {
            YaMuzikAudio.setVolume(YaMuzikAudio.getVolume() + 0.1f); return true;
        }
        return super.mouseClicked(click, doubleClick);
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
