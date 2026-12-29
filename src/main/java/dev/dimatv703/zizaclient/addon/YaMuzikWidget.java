package dev.dimatv703.zizaclient.addon;

import net.minecraft.client.Minecraft;
import su.zizaclient.api.addon.feature.AddonWidget;
import su.zizaclient.api.addon.feature.AddonWidgetContext;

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
                : track.artists() + " — " + track.title();

        // Keep CatLean's known-good widget renderer. Prefix the label with a
        // music glyph so the widget remains recognizable even with its default icon.
        String title = "♫  " + fullTitle;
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

        context.drawSingleLine(title);
        context.setBounds(client.font.width(title) + 4.0f, client.font.lineHeight + 2.0f);
    }

    @Override
    public void update() {
        // The widget reads the current track directly from YaMuzikState.
    }
}
