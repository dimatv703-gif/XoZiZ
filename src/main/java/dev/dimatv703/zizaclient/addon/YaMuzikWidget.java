package dev.dimatv703.zizaclient.addon;

import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;
import su.catlean.client.services.ThemeManager;

public final class YaMuzikWidget extends AddonWidget {
    private static final float COMPACT_WIDTH = 148.0f;
    private static final float COMPACT_HEIGHT = 14.0f;

    public YaMuzikWidget() { super("yamuzik"); }

    @Override
    public void render(AddonWidgetContext context) {
        YandexMusicClient.Track track = YaMuzikState.getCurrent();
        if (track == null) {
            context.setBounds(0.0f, 0.0f);
            return;
        }

        // Keep the HUD widget deliberately compact so it no longer covers the
        // player's hand/arm. The fit renderer clips long artist/title strings.
        context.setBounds(COMPACT_WIDTH, COMPACT_HEIGHT);
        String label = track.artists().isBlank()
                ? track.title()
                : track.artists() + " - " + track.title();

        // A small music glyph replaces the oversized animated equalizer block.
        context.drawSingleLineWithLeadingIcon("♫", label);
    }

    @Override public void update() { }
}
