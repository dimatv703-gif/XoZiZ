package dev.dimatv703.zizaclient.addon;

import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

public final class YaMuzikWidget extends AddonWidget {
    private static final float COMPACT_WIDTH = 148.0f;
    private static final float COMPACT_HEIGHT = 11.0f;

    public YaMuzikWidget() { super("yamuzik"); }

    @Override
    public void render(AddonWidgetContext context) {
        YandexMusicClient.Track track = YaMuzikState.getCurrent();
        if (track == null) {
            context.setBounds(0.0f, 0.0f);
            return;
        }

        context.setBounds(COMPACT_WIDTH, COMPACT_HEIGHT);
        String label = track.artists().isBlank()
                ? track.title()
                : track.artists() + " - " + track.title();
        context.drawSingleLineWithLeadingIcon("♫", label);
    }

    @Override public void update() { }
}
