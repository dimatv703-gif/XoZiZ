package dev.dimatv703.zizaclient.addon;

import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

public final class YaMuzikWidget extends AddonWidget {
    // Spaces keep all four columns visibly separated in the HUD font.
    private static final String[] PLAYING_BARS = {
            "▂ ▅ ▃ ▇",
            "▅ ▂ ▇ ▃",
            "▇ ▃ ▂ ▅",
            "▃ ▇ ▅ ▂"
    };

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

        if (YaMuzikAudio.isPlaying() && !YaMuzikAudio.isPaused()) {
            int frame = (int) ((System.currentTimeMillis() / 160L) % PLAYING_BARS.length);
            context.drawSingleLineWithLeadingIcon(PLAYING_BARS[frame], artistAndTitle);
        } else {
            context.drawSingleLinePlainFit(artistAndTitle);
        }
    }

    @Override
    public void update() {
        // The widget reads the current track and playback state directly.
    }
}
