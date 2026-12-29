package dev.dimatv703.zizaclient.addon;

import net.minecraft.client.Minecraft;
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

        Minecraft client = Minecraft.getInstance();
        String fullTitle = track.artists().isBlank()
                ? track.title()
                : track.title() + " — " + track.artists();

        // Music widget uses a clean text-only plate: no missing SVG icon or divider.
        String title = fullTitle;
        int maxWidth = 220;
        while (!title.isEmpty() && client.font.width(title) > maxWidth) {
            title = title.substring(0, title.length() - 1);
        }
        if (!title.equals("♫  " + fullTitle)) {
            while (!title.isEmpty() && client.font.width(title + "…") > maxWidth) {
                title = title.substring(0, title.length() - 1);
            }
            title += "…";
        }

        context.drawSingleLinePlain(title);
        context.setBounds(client.font.width(title) + 4.0f, client.font.lineHeight + 2.0f);
    }

    @Override
    public void update() {
        // The widget reads the current track directly from YaMuzikState.
    }
}
