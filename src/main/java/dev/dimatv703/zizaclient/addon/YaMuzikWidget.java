package dev.dimatv703.zizaclient.addon;

import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

public final class YaMuzikWidget extends AddonWidget {
    public YaMuzikWidget() {
        super("yamuzik");
    }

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
        String playbackIcon = YaMuzikAudio.isPlaying() && !YaMuzikAudio.isPaused()
                ? "♫ "
                : "";
        context.drawSingleLinePlainFit(playbackIcon + artistAndTitle);
    }

    @Override
    public void update() {
        // The widget reads the current track and playback state directly.
    }
}
