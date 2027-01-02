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
import su.catlean.utils.render.Render2D;
import su.catlean.utils.render.Identifiers;
import dev.dimatv703.zizaclient.addon.YaMuzikAudio;
import dev.dimatv703.zizaclient.addon.YaMuzikState;
import dev.dimatv703.zizaclient.addon.YandexMusicClient;

/** Compact music HUD for the active YaMuzik playback session. */
public final class MuzikLVWidget extends Widget {
    public static final MuzikLVWidget INSTANCE = new MuzikLVWidget();
    private static final Identifier COVER_PLACEHOLDER =
            Identifiers.computeIdentifier("catlean", "textures/ui/windows/config.png");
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
            if (!url.equals(coverUrl)) {
                coverUrl = url;
                coverTexture = null;
            }
            if (coverTexture == null) {
                coverTexture = RemoteTextureCache.INSTANCE.computeIdentifier(coverUrl);
            }
        }
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        YandexMusicClient.Track track = YaMuzikState.getCurrent();
        float x = getAmount3();
        float y = getAmount4();
        float width = 184.0F;
        float height = 54.0F;

        if (track == null) {
            // Keep the widget completely invisible until playback supplies a track.
            updateAmount(0.0F, 0.0F);
            return;
        }

        // Use the immediate textured-quad path so the backdrop cannot be drawn
        // over the text and controls later in the HUD render pass.
        Widget.defaultImpl(this, context.pose(), x, y, width, height,
                0.0F, false, 32, null);

        Color accent = ThemeManager.INSTANCE.getColor2();
        Color primary = ThemeManager.INSTANCE.getColor7();
        Color secondary = ThemeManager.INSTANCE.getColor8();
        Color muted = ThemeManager.INSTANCE.getColor11();

        // Album artwork.
        BoxPass.render(x + 6.0F, y + 6.0F, 42.0F, 42.0F, 4.0F,
                muted, muted, muted, muted, context.pose(), 1.0F, accent);
        if (coverTexture != null && !coverTexture.equals(COVER_PLACEHOLDER)) {
            Render2D.defaultImpl(Render2D.INSTANCE, (Matrix3x2f) context.pose(), coverTexture,
                    x + 7.0F, y + 7.0F, 40.0F, 40.0F, Color.WHITE,
                    null, null, null, 0.0F, 0.0F, 1.0F, 1.0F, false, 17280, null);
        } else {
            this.render(context, "♪", x + 21.0F, y + 18.0F, accent);
        }

        // Track metadata and a subtle live playback indicator.
        String title = fit(track.title(), 22);
        String artist = fit(track.artists(), 26);
        Fonts.getFontRenderer5().render(context, title, x + 55.0F, y + 7.0F, primary);
        Fonts.getFontRenderer6().render(context, artist, x + 55.0F, y + 20.0F, secondary);

        boolean paused = YaMuzikAudio.isPaused();
        if (!paused) {
            for (int i = 0; i < 3; i++) {
                float barHeight = 3.0F + (float) Math.sin(
                        System.currentTimeMillis() / 170.0 + i * 1.2) * 2.0F + 2.0F;
                float barX = x + 160.0F + i * 3.5F;
                BoxPass.render(barX, y + 13.0F - barHeight * 0.5F,
                        2.0F, barHeight, 1.0F, accent, accent, accent, accent,
                        context.pose(), 0.0F, accent);
            }
        }

        // Progress and elapsed/total time.
        long duration = Math.max(0L, track.durationMs());
        long position = Math.max(0L, YaMuzikAudio.getPositionMs());
        if (duration > 0L) position = Math.min(duration, position);
        float progress = duration > 0L ? Math.min(1.0F, (float) position / duration) : 0.0F;
        float barX = x + 55.0F;
        float barY = y + 36.0F;
        float barWidth = 121.0F;
        BoxPass.render(barX, barY, barWidth, 3.0F, 1.5F,
                muted, muted, muted, muted, context.pose(), 0.0F, muted);
        if (progress > 0.0F) {
            BoxPass.render(barX, barY, Math.max(2.0F, barWidth * progress), 3.0F, 1.5F,
                    accent, accent, accent, accent, context.pose(), 0.0F, accent);
        }
        String elapsed = formatTime(position);
        String total = formatTime(duration);
        Fonts.getFontRenderer().render(context, elapsed, barX, y + 43.0F, secondary);
        Fonts.getFontRenderer().render(context, total,
                barX + barWidth - Fonts.getFontRenderer().computeAmount(total),
                y + 43.0F, secondary);

        // Real pause/resume hit target; no fake next/previous controls.
        String control = paused ? "▶" : "Ⅱ";
        Fonts.getFontRenderer5().render(context, control, x + 163.0F, y + 24.0F, accent);

        updateAmount(width, height);
    }

    @Override
    public void onInput$Action(int key, InputEvent.Action action) {
        if (key == 0 && action == InputEvent.Action.Press
                && YaMuzikState.getCurrent() != null
                && WidgetManager.INSTANCE.getAmount() >= getAmount3() + 157.0F
                && WidgetManager.INSTANCE.getAmount() <= getAmount3() + 181.0F
                && WidgetManager.INSTANCE.getAmount2() >= getAmount4() + 20.0F
                && WidgetManager.INSTANCE.getAmount2() <= getAmount4() + 49.0F) {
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
