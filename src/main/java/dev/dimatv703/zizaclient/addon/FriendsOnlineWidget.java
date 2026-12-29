package dev.dimatv703.zizaclient.addon;

import net.minecraft.client.Minecraft;
import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

import java.util.ArrayList;
import java.util.List;

public final class FriendsOnlineWidget extends AddonWidget {
    public FriendsOnlineWidget() {
        super("friends-online");
    }

    @Override
    public void render(AddonWidgetContext context) {
        Minecraft client = Minecraft.getInstance();
        List<String> friends = FriendsACModule.INSTANCE.getOnlineFriends();
        List<String> lines = new ArrayList<>();

        if (client.player == null || client.level == null) {
            lines.add("Friends: not connected");
        } else {
            lines.add("Friends online (" + friends.size() + ")");
            for (String friend : friends) {
                String line = "• " + friend;
                int maxWidth = 220;
                while (!line.isEmpty() && client.font.width(line) > maxWidth) {
                    line = line.substring(0, line.length() - 1);
                }
                if (!line.equals("• " + friend)) {
                    while (!line.isEmpty() && client.font.width(line + "…") > maxWidth) {
                        line = line.substring(0, line.length() - 1);
                    }
                    line += "…";
                }
                lines.add(line);
            }
        }

        String text = String.join("\n", lines);
        if (lines.size() == 1) {
            context.drawSingleLineWithLeadingIcon("♧", text);
        } else {
            context.drawSingleLine(text);
        }

        int width = 0;
        for (String line : lines) {
            width = Math.max(width, client.font.width(line));
        }
        context.setBounds(Math.min(240, width + 24) + 4.0f,
                (lines.size() * client.font.lineHeight) + 2.0f);
    }

    @Override
    public void update() {
    }
}
