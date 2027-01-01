package dev.dimatv703.zizaclient.addon;

import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

public final class YaMuzikWidget extends AddonWidget {
    public YaMuzikWidget() { super("yamuzik"); }

    @Override
    public void render(AddonWidgetContext context) {
        YandexMusicClient.Track track = YaMuzikState.getCurrent();
        if (track == null) {
            context.setBounds(0.0f, 0.0f);
            return;
        }

        String artistAndTitle = track.artists().isBlank()
                ? track.title()
                : track.artists() + " — " + track.title();

        if (YaMuzikAudio.isPlaying() && !YaMuzikAudio.isPaused()) {
            int frame = (int) ((System.currentTimeMillis() / 160L) % 4L);
            context.drawSingleLineWithEqualizer(artistAndTitle, frame);
        } else {
            context.drawSingleLinePlainFit(artistAndTitle);
        }
    }

    @Override public void update() { }
}