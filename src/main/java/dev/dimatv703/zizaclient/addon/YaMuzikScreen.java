package dev.dimatv703.zizaclient.addon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public final class YaMuzikScreen extends Screen {
    private final Screen parent;
    private static final List<YandexMusicClient.Track> tracks = new ArrayList<>();
    private final List<Button> trackButtons = new ArrayList<>();
    private static String status = YandexMusicClient.isAuthorized() ? "Аккаунт подключён" : "Подключи аккаунт Яндекс Музыки";
    private EditBox search;
    private Button previousPageButton;
    private Button nextPageButton;
    private Button pauseButton;
    private static int currentTrack = -1;
    private static int listOffset = 0;
    private int visibleRows = 5;
    private static String activeTab = "Лайкнутые";
    private static boolean likesLoading = false;
    private static String savedSearchQuery = "";

    public YaMuzikScreen(Screen parent) {
        super(Component.literal("YaMuzik"));
        this.parent = parent;
    }

    @Override protected void init() {
        int panelWidth = Math.min(500, width - 32);
        int left = (width - panelWidth) / 2;
        visibleRows = Math.max(3, Math.min(7, (height - 245) / 25));

        addRenderableWidget(Button.builder(Component.literal("Аккаунт / вход"), b -> login())
                .bounds(left + panelWidth - 126, 35, 116, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Поиск"), b -> selectTab("Поиск"))
                .bounds(left + 10, 65, 145, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Моя волна"), b -> loadWave())
                .bounds(left + 162, 65, 145, 22).build());
        addRenderableWidget(Button.builder(Component.literal("♥ Лайкнутые"), b -> loadLikes())
                .bounds(left + 314, 65, 145, 22).build());

        search = new EditBox(font, left + 10, 96, panelWidth - 100, 22, Component.literal("Поиск"));
        search.setHint(Component.literal("Название трека или исполнитель"));
        search.setValue(savedSearchQuery);
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("Найти"), b -> search())
                .bounds(left + panelWidth - 82, 96, 72, 22).build());

        previousPageButton = Button.builder(Component.literal("‹ Назад"), b -> changeListPage(-1))
                .bounds(left + 10, height - 88, 90, 20).build();
        nextPageButton = Button.builder(Component.literal("Далее ›"), b -> changeListPage(1))
                .bounds(left + panelWidth - 100, height - 88, 90, 20).build();
        addRenderableWidget(previousPageButton);
        addRenderableWidget(nextPageButton);

        int controlY = height - 55;
        addRenderableWidget(Button.builder(Component.literal("−"), b -> YaMuzikAudio.setVolume(YaMuzikAudio.getVolume() - 0.1f))
                .bounds(left + 10, controlY, 34, 22).build());
        addRenderableWidget(Button.builder(Component.literal("⏮"), b -> previous()).bounds(left + 55, controlY, 48, 22).build());
        pauseButton = Button.builder(Component.literal(YaMuzikAudio.isPaused() ? "▶" : "Ⅱ"), b -> togglePause())
                .bounds(left + 109, controlY, 48, 22).build();
        addRenderableWidget(pauseButton);
        addRenderableWidget(Button.builder(Component.literal("⏭"), b -> next()).bounds(left + 163, controlY, 48, 22).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> YaMuzikAudio.setVolume(YaMuzikAudio.getVolume() + 0.1f))
                .bounds(left + 220, controlY, 34, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                .bounds(left + panelWidth - 94, controlY, 84, 22).build());
        refreshTrackButtons();
        if (activeTab.equals("Лайкнутые") && tracks.isEmpty() && !likesLoading) loadLikes();
    }

    private void selectTab(String tab) {
        activeTab = tab;
        status = tab.equals("Поиск") ? "Введи запрос и нажми «Найти»" : "Выбрана вкладка: " + tab;
        currentTrack = findCurrentTrack();
        listOffset = 0;
        refreshTrackButtons();
    }

    private void login() {
        status = "Запрашиваю код авторизации...";
        YandexMusicClient.beginDeviceLogin(code -> Minecraft.getInstance().execute(() -> {
            status = "Код: " + code.userCode() + " · " + code.verificationUrl();
            try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI.create(code.verificationUrl())); }
            catch (Exception ignored) {}
        }), result -> Minecraft.getInstance().execute(() -> status = result));
    }

    private void search() {
        String query = search.getValue().trim();
        savedSearchQuery = query;
        if (query.isEmpty()) { status = "Сначала введи название или исполнителя"; return; }
        activeTab = "Поиск";
        status = "Ищу музыку...";
        runLoad(() -> YandexMusicClient.search(query));
    }

    private void loadLikes() {
        activeTab = "Лайкнутые";
        if (!likesLoading) {
            likesLoading = true;
            status = "Загружаю медиатеку...";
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
        refreshTrackButtons();
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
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
                status = loaded.isEmpty() ? "Список пуст — проверь аккаунт или подписку" : "Загружено треков: " + tracks.size();
                refreshTrackButtons();
                if (activeTab.equals("Моя волна") && !loaded.isEmpty()) {
                    play(0);
                }
            }
        }));
    }

    private void changeListPage(int direction) {
        listOffset = Math.max(0, Math.min(Math.max(0, tracks.size() - visibleRows), listOffset + direction * visibleRows));
        refreshTrackButtons();
    }

    private void refreshTrackButtons() {
        for (Button button : List.copyOf(trackButtons)) removeWidget(button);
        trackButtons.clear();
        int panelWidth = Math.min(500, width - 32);
        int left = (width - panelWidth) / 2;
        for (int row = 0; row < visibleRows && listOffset + row < tracks.size(); row++) {
            int index = listOffset + row;
            YandexMusicClient.Track track = tracks.get(index);
            String label = track.artists() + " — " + track.title();
            if (label.length() > 60) label = label.substring(0, 57) + "…";
            Button button = Button.builder(Component.literal(label), b -> play(index))
                    .bounds(left + 10, 124 + row * 25, panelWidth - 20, 22).build();
            trackButtons.add(button);
            addRenderableWidget(button);
        }
        if (previousPageButton != null) previousPageButton.active = listOffset > 0;
        if (nextPageButton != null) nextPageButton.active = listOffset + visibleRows < tracks.size();
    }

    private void play(int index) {
        if (index < 0 || index >= tracks.size()) return;
        currentTrack = index;
        if (index < listOffset || index >= listOffset + visibleRows)
            listOffset = (index / visibleRows) * visibleRows;
        YandexMusicClient.Track track = tracks.get(index);
        if (activeTab.equals("Моя волна")) YandexMusicClient.markWaveTrackPlayed(track);
        status = "Загружаю аудио: " + track;
        refreshTrackButtons();
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try { return YandexMusicClient.streamUrl(track); }
            catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((url, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                status = "Ошибка аудио: " + cause.getMessage();
            } else {
                status = "Получаю аудиопоток: " + track;
                YaMuzikState.setCurrent(track);
                YaMuzikAudio.play(url,
                        () -> Minecraft.getInstance().execute(() -> status = "Сейчас играет: " + track),
                        () -> Minecraft.getInstance().execute(this::next),
                        message -> Minecraft.getInstance().execute(() -> status = message));
            }
        }));
    }

    private int findCurrentTrack() {
        YandexMusicClient.Track playing = YaMuzikState.getCurrent();
        if (playing == null) return -1;
        for (int i = 0; i < tracks.size(); i++) {
            if (tracks.get(i).id().equals(playing.id())) return i;
        }
        return -1;
    }

    private void next() {
        if (tracks.isEmpty()) return;
        int nextIndex = currentTrack < 0 ? 0 : currentTrack + 1;
        if (nextIndex < tracks.size()) { play(nextIndex); return; }
        if (activeTab.equals("Моя волна")) { loadMoreWave(); return; }
        play(0);
    }

    private void loadMoreWave() {
        status = "Подбираю следующую партию...";
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try { return YandexMusicClient.nextWaveBatch(); }
            catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((loaded, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                status = "Ошибка Моей волны: " + cause.getMessage();
            } else if (loaded == null || loaded.isEmpty()) {
                status = "Яндекс пока не предложил новые треки. Попробуй перезапустить волну.";
            } else {
                int firstNew = tracks.size();
                tracks.addAll(loaded);
                status = "Новая партия: " + loaded.size() + " треков";
                refreshTrackButtons();
                play(firstNew);
            }
        }));
    }

    private void previous() {
        if (tracks.isEmpty()) return;
        if (currentTrack <= 0) {
            if (currentTrack == 0) play(0);
            return;
        }
        play(currentTrack - 1);
    }

    private void togglePause() {
        YaMuzikAudio.togglePause();
        boolean paused = YaMuzikAudio.isPaused();
        status = paused ? "Пауза" : "Воспроизведение";
        if (pauseButton != null) pauseButton.setMessage(Component.literal(paused ? "▶" : "Ⅱ"));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int panelWidth = Math.min(500, width - 32);
        int left = (width - panelWidth) / 2;
        graphics.fill(0, 0, width, height, 0x99050910);
        graphics.fill(left - 1, 21, left + panelWidth + 1, height - 21, 0xFF070B12);
        graphics.fill(left, 22, left + panelWidth, height - 22, 0xF0141B28);
        graphics.fill(left, 22, left + panelWidth, 62, 0xFF1C2638);
        graphics.fill(left, 22, left + 3, height - 22, 0xFF8B5CF6);
        graphics.fill(left + 3, 59, left + panelWidth, 60, 0xFF34435B);
        graphics.centeredText(font, Component.literal("ZIZACLIENT  /  YA.MUZIK"), width / 2, 29, 0xFFB69CFF);
        graphics.centeredText(font, Component.literal("Яндекс Музыка"), width / 2, 43, 0xFFFFFFFF);
        graphics.centeredText(font, Component.literal(activeTab + "  ·  " + tracks.size() + " треков"), width / 2, 111, 0xFFC5B2F4);
        graphics.fill(left + 8, 121, left + panelWidth - 8, height - 116, 0xB8090E17);
        graphics.fill(left + 8, 121, left + panelWidth - 8, 122, 0xFF35435A);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.fill(left + 10, height - 112, left + panelWidth - 10, height - 94, 0xFF1C2636);
        graphics.centeredText(font, Component.literal(status), width / 2, height - 105, 0xFFD5C7F5);
        graphics.centeredText(font, Component.literal("ГРОМКОСТЬ  " + Math.round(YaMuzikAudio.getVolume() * 100) + "%"), left + panelWidth - 140, height - 48, 0xFFC5B2F4);
        YandexMusicClient.Track playing = YaMuzikState.getCurrent();
        if (playing != null) {
            String now = playing.artists() + " — " + playing.title();
            if (now.length() > 56) now = now.substring(0, 55) + "…";
            graphics.centeredText(font, Component.literal(now), width / 2, height - 72, 0xFFB78CFF);
        }
    }

    @Override public void onClose() {
        if (search != null) savedSearchQuery = search.getValue();
        Minecraft.getInstance().gui.setScreen(parent);
    }
    @Override public boolean isPauseScreen() { return false; }
}
