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

/** Standalone zizaClient-styled music application UI; deliberately uses no vanilla widgets. */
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
    private static String activeTab = "Liked";
    private static boolean likesLoading = false;
    private static String savedSearchQuery = "";
    private String searchQuery = savedSearchQuery;
    private boolean searchFocused = false;
    private int visibleRows = 5;
    private float uiScale = 0.78f;
    private float uiLeft;
    private float uiTop;
    private GuiGraphicsExtractor renderContext;
    private final List<TextCommand> pendingText = new ArrayList<>();

    public YaMuzikScreen(Screen parent) {
        super(Component.literal("zizaClient YaMuzik"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        updateLayout();
        visibleRows = 5;
        if (activeTab.equals("Liked") && tracks.isEmpty() && !likesLoading) loadLikes();
    }

    private void updateLayout() {
        uiScale = Math.min(1.0f, Math.min((width - 32.0f) / 620.0f, (height - 32.0f) / 410.0f));
        uiScale = Math.max(0.35f, uiScale);
        uiLeft = (width - 620.0f * uiScale) / 2.0f;
        uiTop = (height - 410.0f * uiScale) / 2.0f;
    }

    private int panelLeft() { return 0; }
    private int panelTop() { return 0; }
    private int panelWidth() { return 620; }
    private int panelHeight() { return 410; }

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
                        () -> Minecraft.getInstance().execute(() -> status = "Now playing: " + track.title()),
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
        // Keep the reliable GUI fill path here. TexturedQuadPass depends on the
        // ClickGUI blur/render pipeline and can make a standalone Screen disappear.
        int left = Math.round(x), top = Math.round(y);
        int width = Math.max(1, Math.round(w)), height = Math.max(1, Math.round(h));
        int r = Math.max(3, Math.round(radius));
        fillRounded(g, left, top, width, height, r, toned(outline, 145).getRGB());
        int inset = Math.max(1, Math.min(2, r / 4));
        fillRounded(g, left + inset, top + inset, width - inset * 2, height - inset * 2,
                Math.max(2, r - inset), toned(fill, 64).getRGB());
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
        drawPanel(g, x, y, size, size, 8.0f, new Color(0, 0, 0, 0),
                new Color(255, 255, 255, 65));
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
        pendingText.add(new TextCommand(Fonts.getFontRenderer(), value, x, y, color, false));
    }

    private void drawCenteredLabel(GuiGraphicsExtractor g, String value, float x, float y, Color color) {
        pendingText.add(new TextCommand(Fonts.getFontRenderer6(), value, x, y, color, true));
    }

    private void drawBrandLabel(GuiGraphicsExtractor g, String value, float x, float y, Color color) {
        drawLabel(g, value, x, y, color);
    }

    private void drawMainTitle(GuiGraphicsExtractor g, String value, float x, float y, Color color) {
        pendingText.add(new TextCommand(Fonts.getFontRenderer7(), value, x, y, color, false));
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h,
                            String label, boolean active, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        Color fill = active ? toned(ThemeManager.INSTANCE.getColor2(), 125)
                : hover ? toned(ThemeManager.INSTANCE.getColor5(), 88) : toned(ThemeManager.INSTANCE.getColor4(), 58);
        Color outline = active ? ThemeManager.INSTANCE.getColor2().brighter()
                : ThemeManager.INSTANCE.getColor6();
        drawPanel(g, x, y, w, h, 11.0f, fill, outline);
        drawCenteredLabel(g, label, x + w / 2.0f, y + h / 2.0f,
                active ? Color.WHITE : ThemeManager.INSTANCE.getColor7());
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
        updateLayout();
        if (!backgroundTextureLoaded) {
            try (InputStream input = YaMuzikScreen.class.getResourceAsStream(
                    "/assets/catlean/textures/gui/yamuzik_background.jpg")) {
                if (input == null) throw new IllegalStateException("YaMuzik background is missing");
                BufferedImage decoded = ImageIO.read(input);
                if (decoded == null) throw new IllegalStateException("Invalid YaMuzik background");
                int imageWidth = decoded.getWidth();
                int imageHeight = decoded.getHeight();
                if (imageWidth <= 0 || imageHeight <= 0 || (long) imageWidth * imageHeight > 16777216L)
                    throw new IllegalStateException("Invalid YaMuzik background dimensions");
                NativeImage nativeImage = new NativeImage(imageWidth, imageHeight, false);
                for (int py = 0; py < imageHeight; py++)
                    for (int px = 0; px < imageWidth; px++)
                        nativeImage.setPixel(px, py, decoded.getRGB(px, py));
                MinecraftHolder.getMinecraft().getTextureManager().register(BACKGROUND_TEXTURE,
                        (AbstractTexture) new DynamicTexture(() -> "yamuzik_background", nativeImage));
                backgroundTextureLoaded = true;
            } catch (Exception exception) {
                System.err.println("[LOVEGIRLS] Failed to load YaMuzik background: " + exception);
                return;
            }
        }
        g.blit(BACKGROUND_TEXTURE, Math.round(uiLeft), Math.round(uiTop),
                Math.round(uiLeft + 620.0f * uiScale), Math.round(uiTop + 410.0f * uiScale),
                0.0F, 1.0F, 0.0F, 1.0F);
    }

    public void renderOverlay(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // CatLean renders the auxiliary GUI state after RenderScreenEvent. Queue text here,
        // then draw its glyph meshes from Release2DEvent after the panels have been rendered.
        pendingText.clear();
        renderContext = g;
        updateLayout();
        g.pose().pushMatrix();
        g.pose().translate(uiLeft, uiTop);
        g.pose().scale(uiScale);
        int renderMouseX = Math.round((mouseX - uiLeft) / uiScale);
        int renderMouseY = Math.round((mouseY - uiTop) / uiScale);
        mouseX = renderMouseX;
        mouseY = renderMouseY;
        int x = panelLeft(), y = panelTop(), w = panelWidth(), h = panelHeight();
        Color surface = ThemeManager.INSTANCE.getColor4();
        Color outline = ThemeManager.INSTANCE.getColor6();
        Color text = ThemeManager.INSTANCE.getColor7();
        Color muted = ThemeManager.INSTANCE.getColor8();

        // Reuse the client's blurred glass panels, theme palette, custom font atlas and rounded shader.
        drawPanel(g, x - 5, y - 5, w + 10, h + 10, 18.0f,
                new Color(0, 0, 0, 90), new Color(0, 0, 0, 0));
        drawPanel(g, x, y, w, h, 16.0f, surface, outline);
        drawPanel(g, x + 12, y + 12, 176, h - 24, 14.0f,
                ThemeManager.INSTANCE.getColor5(), outline);
        drawPanel(g, x + 198, y + 12, w - 210, 54, 14.0f,
                ThemeManager.INSTANCE.getColor5(), outline);

        drawBrandLabel(g, "zizaClient", x + 30, y + 27, ThemeManager.INSTANCE.getColor2());
        drawMainTitle(g, "YA.MUZIK", x + 30, y + 48, text);
        drawLabel(g, "PERSONAL AUDIO SYSTEM", x + 30, y + 72, muted);

        drawButton(g, x + 22, y + 104, 156, 31, "⌕  SEARCH",
                activeTab.equals("Search"), mouseX, mouseY);
        drawButton(g, x + 22, y + 143, 156, 31, "〰  MY WAVE",
                activeTab.equals("My Wave"), mouseX, mouseY);
        drawButton(g, x + 22, y + 182, 156, 31, "♡  LIKED",
                activeTab.equals("Liked"), mouseX, mouseY);
        drawLabel(g, "OUTPUT LEVEL", x + 24, y + 250, muted);
        drawLabel(g, Math.round(YaMuzikAudio.getVolume() * 100) + "%", x + 143, y + 250,
                ThemeManager.INSTANCE.getColor2());
        int volumeX = x + 24, volumeY = y + 264, volumeW = 148;
        g.fill(volumeX, volumeY, volumeX + volumeW, volumeY + 4,
                toned(ThemeManager.INSTANCE.getColor8(), 145).getRGB());
        g.fill(volumeX, volumeY, volumeX + Math.round(volumeW * YaMuzikAudio.getVolume()), volumeY + 4,
                ThemeManager.INSTANCE.getColor2().getRGB());
        int knobX = volumeX + Math.round(volumeW * YaMuzikAudio.getVolume());
        fillRounded(g, knobX - 4, volumeY - 3, 8, 10, 4, Color.WHITE.getRGB());
        long visualTime = System.currentTimeMillis();
        for (int bar = 0; bar < 18; bar++) {
            double phase = visualTime / 170.0 + bar * 0.72;
            int barHeight = YaMuzikAudio.isPlaying() && !YaMuzikAudio.isPaused()
                    ? 3 + (int)(Math.abs(Math.sin(phase) * Math.cos(phase * 0.37)) * 13) : 3;
            int bx = x + 25 + bar * 8;
            fillRounded(g, bx, y + 291 - barHeight, 4, barHeight, 2,
                    toned(ThemeManager.INSTANCE.getColor2(), 190).getRGB());
        }

        drawLabel(g, "LIBRARY / STREAM", x + 216, y + 27, muted);
        drawMainTitle(g, activeTab.toUpperCase(), x + 216, y + 49, text);
        drawButton(g, x + w - 154, y + 24, 132, 30, "ACCOUNT",
                false, mouseX, mouseY);

        int searchY = y + 80;
        drawPanel(g, x + 198, searchY, w - 210, 36, 12.0f,
                ThemeManager.INSTANCE.getColor5(), searchFocused ? ThemeManager.INSTANCE.getColor2() : outline);
        String shownQuery = searchQuery.isEmpty() ? "Type a track or artist..." : searchQuery;
        if (searchFocused) shownQuery += " |";
        shownQuery = fitText(shownQuery, w - 340, Fonts.getFontRenderer());
        drawLabel(g, shownQuery, x + 214, searchY + 18,
                searchQuery.isEmpty() ? muted : text);
        drawButton(g, x + w - 102, searchY + 2, 82, 32, "SEARCH",
                false, mouseX, mouseY);

        int listTop = y + 132;
        int rowHeight = 38;
        int listBottom = y + h - 118;
        drawPanel(g, x + 198, listTop, w - 210, listBottom - listTop, 15.0f,
                ThemeManager.INSTANCE.getColor5(), outline);
        drawLabel(g, tracks.size() + " TRACKS", x + 218, listTop + 17, muted);
        int rows = Math.min(visibleRows, Math.max(0, (listBottom - listTop - 34) / rowHeight));
        for (int row = 0; row < rows && listOffset + row < tracks.size(); row++) {
            int index = listOffset + row;
            YandexMusicClient.Track track = tracks.get(index);
            int ry = listTop + 28 + row * rowHeight;
            boolean hover = mouseX >= x + 206 && mouseX <= x + w - 20
                    && mouseY >= ry && mouseY <= ry + 34;
            if (index == currentTrack || hover) {
                drawPanel(g, x + 206, ry, w - 226, 34, 10.0f,
                        index == currentTrack ? ThemeManager.INSTANCE.getColor10()
                                : ThemeManager.INSTANCE.getColor4(), outline);
            }
            drawCover(g, track.cover(), x + 212, ry + 3, 28);
            float textWidth = w - 290.0f;
            String title = fitText(track.title(), textWidth, Fonts.getFontRenderer6());
            String artists = fitText(track.artists(), textWidth, Fonts.getFontRenderer());
            drawLabel(g, title, x + 250, ry + 9,
                    index == currentTrack ? ThemeManager.INSTANCE.getColor2() : text);
            drawLabel(g, artists, x + 250, ry + 23, muted);
            drawLabel(g, index == currentTrack ? "●" : "›", x + w - 39, ry + 14,
                    index == currentTrack ? ThemeManager.INSTANCE.getColor2() : muted);
        }
        if (tracks.isEmpty()) drawLabel(g, status, x + 218, listTop + 54, muted);

        int bottom = y + h - 102;
        drawPanel(g, x + 198, bottom, w - 210, 88, 15.0f,
                ThemeManager.INSTANCE.getColor5(), outline);
        YandexMusicClient.Track playing = YaMuzikState.getCurrent();
        drawCover(g, playing == null ? null : playing.cover(), x + 212, bottom + 12, 58);
        String now = playing == null ? "Nothing is playing" : playing.title();
        String artistNow = playing == null ? "Choose a track to start" : playing.artists();
        drawLabel(g, fitText(now, 240, Fonts.getFontRenderer6()), x + 282, bottom + 22, text);
        drawLabel(g, fitText(artistNow, 240, Fonts.getFontRenderer()), x + 282, bottom + 39, muted);
        long duration = playing == null ? 0L : playing.durationMs();
        long position = Math.min(duration, YaMuzikAudio.getPositionMs());
        int seekX = x + 282, seekY = bottom + 55, seekW = w - 316;
        g.fill(seekX, seekY, seekX + seekW, seekY + 3, toned(ThemeManager.INSTANCE.getColor8(), 130).getRGB());
        if (duration > 0) g.fill(seekX, seekY, seekX + (int)(seekW * (position / (double)duration)), seekY + 3,
                ThemeManager.INSTANCE.getColor2().getRGB());
        drawLabel(g, formatTime(position) + " / " + formatTime(duration), seekX, bottom + 68, muted);
        drawButton(g, x + 20, bottom + 34, 30, 24, "−", false, mouseX, mouseY);
        drawLabel(g, "VOL " + Math.round(YaMuzikAudio.getVolume() * 100) + "%", x + 58, bottom + 47, muted);
        drawButton(g, x + 108, bottom + 34, 30, 24, "+", false, mouseX, mouseY);
        drawButton(g, x + w / 2 - 100, bottom + 54, 36, 30, "◀", false, mouseX, mouseY);
        drawButton(g, x + w / 2 - 54, bottom + 54, 108, 30,
                YaMuzikAudio.isPaused() ? "▶  PLAY" : "Ⅱ  PAUSE", true, mouseX, mouseY);
        drawButton(g, x + w / 2 + 64, bottom + 54, 36, 30, "▶", false, mouseX, mouseY);
        drawButton(g, x + w - 102, bottom + 54, 82, 30, "CLOSE", false, mouseX, mouseY);
        drawLabel(g, status, x + 218, y + h - 10, muted);

        g.pose().popMatrix();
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
        int x = panelLeft(), y = panelTop(), w = panelWidth(), h = panelHeight();
        int tabY = y + 104, searchY = y + 80;
        int bottom = y + h - 102;
        int listTop = y + 132, listBottom = y + h - 118;
        if (inside(mx, my, x + w - 154, y + 18, 132, 30)) { login(); return true; }
        if (inside(mx, my, x + 22, tabY, 156, 31)) { activeTab = "Search"; status = "Enter a query and press Search"; return true; }
        if (inside(mx, my, x + 22, tabY + 39, 156, 31)) { loadWave(); return true; }
        if (inside(mx, my, x + 22, tabY + 78, 156, 31)) { loadLikes(); return true; }
        if (inside(mx, my, x + 20, y + 256, 156, 18)) {
            float volume = Math.max(0.0f, Math.min(1.0f, (mx - (x + 24)) / 148.0f));
            YaMuzikAudio.setVolume(volume);
            return true;
        }
        // Handle the action button before the enclosing input field.
        if (inside(mx, my, x + w - 102, searchY + 2, 82, 32)) { search(); return true; }
        if (inside(mx, my, x + 198, searchY, w - 210, 36)) { searchFocused = true; return true; }
        if (inside(mx, my, x + 206, listTop + 28, w - 226, listBottom - listTop - 28)) {
            int row = (my - listTop - 28) / 38;
            if (row >= 0 && row < visibleRows) play(listOffset + row);
            return true;
        }
        if (inside(mx, my, x + w / 2 - 108, bottom + 54, 42, 30)) { previous(); return true; }
        if (inside(mx, my, x + w / 2 - 58, bottom + 54, 116, 30)) { togglePause(); return true; }
        if (inside(mx, my, x + w / 2 + 66, bottom + 54, 42, 30)) { next(); return true; }
        if (inside(mx, my, x + w - 100, bottom + 54, 80, 30)) { onClose(); return true; }
        if (inside(mx, my, x + 20, bottom + 34, 30, 24)) {
            YaMuzikAudio.setVolume(YaMuzikAudio.getVolume() - 0.1f); return true;
        }
        if (inside(mx, my, x + 108, bottom + 34, 30, 24)) {
            YaMuzikAudio.setVolume(YaMuzikAudio.getVolume() + 0.1f); return true;
        }
        if (inside(mx, my, x + 218, bottom + 24, w - 252, 12)) {
            YandexMusicClient.Track playing = YaMuzikState.getCurrent();
            if (playing != null && playing.durationMs() > 0) {
                double fraction = Math.max(0.0, Math.min(1.0,
                        (mx - (x + 218)) / (double)(w - 252)));
                YaMuzikAudio.seekTo((long)(playing.durationMs() * fraction));
            }
            return true;
        }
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
