package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ServerInfoService;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;

/** Compact three-pill performance HUD matching the LOVEGIRLS violet theme. */
public final class StatusLVWidget extends Widget {
    public static final StatusLVWidget INSTANCE = new StatusLVWidget();

    private static final float HEIGHT = 22.0F;
    private static final float PILL_WIDTH = 66.0F;
    private static final float GAP = 5.0F;
    private static final Color ACCENT = new Color(174, 66, 255, 235);
    private static final Color SOFT = new Color(196, 132, 255, 225);

    private int fps;
    private int ping = -1;
    private float tps = -1.0F;
    private float shownFps;
    private float shownPing;
    private float shownTps;

    private StatusLVWidget() {
        super("StatusLV");
    }

    @Override
    public void update() {
        var minecraft = MinecraftHolder.getMinecraft();
        fps = minecraft.getFps();

        if (minecraft.player == null || minecraft.level == null || minecraft.getConnection() == null) {
            ping = -1;
            tps = -1.0F;
        } else {
            var info = minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
            ping = info == null ? -1 : info.getLatency();
            tps = ServerInfoService.INSTANCE.getAmount2();
            if (ServerInfoService.INSTANCE.isFlag2()) tps = -1.0F;
        }

        shownFps += (fps - shownFps) * 0.28F;
        if (ping >= 0) shownPing += (ping - shownPing) * 0.28F;
        if (tps >= 0.0F) shownTps += (tps - shownTps) * 0.28F;
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        String[] labels = {"FPS:", "TPS:", "PING:"};
        String[] values = {
            Integer.toString(Math.round(shownFps)),
            tps < 0.0F ? "--" : String.format(Locale.ROOT, "%.1f", shownTps),
            ping < 0 ? "--" : Math.round(shownPing) + "ms"
        };

        float x = getAmount3();
        float y = getAmount4();
        float width = PILL_WIDTH * 3.0F + GAP * 2.0F;

        for (int i = 0; i < 3; i++) {
            float pillX = x + i * (PILL_WIDTH + GAP);
            // Existing native HUD plate renderer supplies rounded corners and theme blur.
            Widget.defaultImpl(this, context.pose(), pillX, y, PILL_WIDTH, HEIGHT,
                    0.0F, false, 96, null);

            this.render(context, labels[i], pillX + 7.0F, y + 6.0F, SOFT);
            float valueWidth = Fonts.getFontRenderer().computeAmount(values[i]);
            this.render(context, values[i], pillX + PILL_WIDTH - valueWidth - 7.0F,
                    y + 6.0F, ThemeManager.INSTANCE.getColor7());

            // Fine violet baseline, deliberately restrained to avoid chunky shapes.
            this.render(context.pose(), pillX + 7.0F, y + HEIGHT - 1.5F, 0.7F);
        }

        updateAmount(width, HEIGHT);
    }
}
