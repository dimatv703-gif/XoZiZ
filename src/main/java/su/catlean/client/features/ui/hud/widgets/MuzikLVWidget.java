package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import su.catlean.api.event.events.client.InputEvent;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.RemoteTextureCache;
import su.catlean.client.render.BoxPass;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;
import su.catlean.client.services.WidgetManager;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Render2D;
import dev.dimatv703.zizaclient.addon.YaMuzikAudio;
import dev.dimatv703.zizaclient.addon.YaMuzikState;
import dev.dimatv703.zizaclient.addon.YandexMusicClient;

/** HUD surface for the existing YaMuzik playback session. */
public final class MuzikLVWidget extends Widget {
    public static final MuzikLVWidget INSTANCE = new MuzikLVWidget();
    private YandexMusicClient.Track cachedTrack;
    private Identifier coverTexture;
    private String coverUrl = "";
    private long lastCoverLookup;

    private MuzikLVWidget() {
        super("muzikLV");
    }

    @Override
    public void update() {
        YandexMusicClient.Track track = YaMuzikState.getCurrent();
        if (track != cachedTrack) {
            cachedTrack = track;
            coverTexture = null;
            coverUrl = "";
        }
        if (track != null && track.cover() != null && !track.cover().isBlank()
                && System.currentTimeMillis() - lastCoverLookup >= 500L) {
            lastCoverLookup = System.currentTimeMillis();
            String url = track.cover().startsWith("http")
                    ? track.cover() : "https://" + track.cover();
            if (!url.equals(coverUrl)) coverUrl = url;
            coverTexture = RemoteTextureCache.INSTANCE.computeIdentifier(coverUrl);
        }
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        YandexMusicClient.Track track = YaMuzikState.getCurrent();
        float x = getAmount3();
        float y = getAmount4();
        float width = 174.0F;
        float height = 48.0F;
        Widget.defaultImpl(this, context.pose(), x, y, width, height, 0.0F, false, 96, null);

        if (track == null) {
            this.render(context, "YAMUZIK", x + 8.0F, y + 7.0F, ThemeManager.INSTANCE.getColor7());
            this.render(context, "Нет активного трека", x + 8.0F, y + 24.0F,
                    ThemeManager.INSTANCE.getColor8());
            updateAmount(width, height);
            return;
        }

        if (coverTexture != null) {
            Render2D.defaultImpl(Render2D.INSTANCE, (Matrix3x2f) context.pose(), coverTexture,
                    x + 6.0F, y + 6.0F, 36.0F, 36.0F, Color.WHITE,
                    null, null, null, 0.0F, 0.0F, 1.0F, 1.0F, false, 17280, null);
        }
        String title = fit(track.title(), 19);
        String artist = fit(track.artists(), 24);
        this.render(context, title, x + 48.0F, y + 6.0F, ThemeManager.INSTANCE.getColor7());
        this.render(context, artist, x + 48.0F, y + 17.0F, ThemeManager.INSTANCE.getColor8());

        long duration = Math.max(0L, track.durationMs());
        long position = Math.min(duration, YaMuzikAudio.getPositionMs());
        float progress = duration > 0L ? (float) position / duration : 0.0F;
        float barX = x + 48.0F;
        float barY = y + 31.0F;
        float barWidth = 117.0F;
        Color trackColor = ThemeManager.INSTANCE.getColor11();
        Color progressColor = ThemeManager.INSTANCE.getColor2();
        BoxPass.render(barX, barY, barWidth, 3.0F, 1.5F,
                trackColor, trackColor, trackColor, trackColor,
                context.pose(), 1.0F, ThemeManager.INSTANCE.getColor12());
        if (progress > 0.0F) {
            BoxPass.render(barX, barY, barWidth * progress, 3.0F, 1.5F,
                    progressColor, progressColor, progressColor, progressColor,
                    context.pose(), 0.0F, progressColor);
        }
        this.render(context, formatTime(position), barX, y + 37.0F, ThemeManager.INSTANCE.getColor8());
        String total = formatTime(duration);
        this.render(context, total, barX + barWidth - Fonts.getFontRenderer().computeAmount(total),
                y + 37.0F, ThemeManager.INSTANCE.getColor8());

        // This control invokes the actual YaMuzik playback state, not a decorative button.
        String control = YaMuzikAudio.isPaused() ? "▶" : "Ⅱ";
        this.render(context, control, x + 153.0F, y + 6.0F, ThemeManager.INSTANCE.getColor2());
        updateAmount(width, height);
    }

    @Override
    public void onInput$Action(int key, InputEvent.Action action) {
        if (key == 0 && action == InputEvent.Action.Press
                && YaMuzikState.getCurrent() != null
                && WidgetManager.INSTANCE.getAmount() >= getAmount3() + 148.0F
                        && WidgetManager.INSTANCE.getAmount() <= getAmount3() + 171.0F
                        && WidgetManager.INSTANCE.getAmount2() >= getAmount4() + 2.0F
                        && WidgetManager.INSTANCE.getAmount2() <= getAmount4() + 20.0F) {
            YaMuzikAudio.togglePause();
            return;
        }
        super.onInput$Action(key, action);
    }

    private static String fit(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, Math.max(1, max - 1)) + "…";
    }

    private static String formatTime(long millis) {
        long seconds = Math.max(0L, millis / 1000L);
        return String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
    }
}
