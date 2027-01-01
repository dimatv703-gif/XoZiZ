package su.catlean.client.features.ui.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.BoxPass;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ServerInfoService;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;

/** Live FPS/TPS/PING widget; unavailable server values are shown as dashes. */
public final class StatusLVWidget extends Widget {
    public static final StatusLVWidget INSTANCE = new StatusLVWidget();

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
        if (MinecraftHolder.getMinecraft().player == null
                || MinecraftHolder.getMinecraft().level == null
                || MinecraftHolder.getMinecraft().getConnection() == null) {
            fps = MinecraftHolder.getMinecraft().getFps();
            ping = -1;
            tps = -1.0F;
        } else {
            fps = MinecraftHolder.getMinecraft().getFps();
            var connection = MinecraftHolder.getMinecraft().getConnection();
            var playerInfo = connection.getPlayerInfo(MinecraftHolder.getMinecraft().player.getUUID());
            ping = playerInfo == null ? -1 : playerInfo.getLatency();
            tps = ServerInfoService.INSTANCE.getAmount2();
            if (ServerInfoService.INSTANCE.isFlag2()) tps = -1.0F;
        }

        shownFps += (fps - shownFps) * 0.28F;
        if (ping >= 0) shownPing += (ping - shownPing) * 0.28F;
        if (tps >= 0.0F) shownTps += (tps - shownTps) * 0.28F;
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        String fpsText = Math.round(shownFps) + "";
        String pingText = ping < 0 ? "--" : Math.round(shownPing) + "";
        String tpsText = tps < 0.0F ? "--" : String.format(java.util.Locale.ROOT, "%.1f", shownTps);
        String[] labels = {"FPS", "TPS", "PING"};
        String[] values = {fpsText, tpsText, pingText};
        float[] widths = new float[3];
        float width = 13.0F;
        for (int i = 0; i < 3; i++) {
            widths[i] = Math.max(Fonts.getFontRenderer().computeAmount(labels[i]),
                    Fonts.getFontRenderer().computeAmount(values[i]));
            width += widths[i] + 24.0F;
        }
        float x = getAmount3();
        float y = getAmount4();
        float height = 25.0F;
        Widget.defaultImpl(this, context.pose(), x, y, width, height, 0.0F, false, 96, null);

        float cursor = x + 8.0F;
        for (int i = 0; i < 3; i++) {
            BoxPass.render(cursor, y + 8.0F, 3.0F, 3.0F, 1.0F,
                    ThemeManager.INSTANCE.getColor2(), ThemeManager.INSTANCE.getColor3(),
                    ThemeManager.INSTANCE.getColor3(), ThemeManager.INSTANCE.getColor2(),
                    context.pose(), 0.0F, ThemeManager.INSTANCE.getColor2());
            this.render(context, labels[i], cursor + 7.0F, y + 4.0F, ThemeManager.INSTANCE.getColor8());
            this.render(context, values[i], cursor + 7.0F, y + 13.0F, ThemeManager.INSTANCE.getColor7());
            cursor += widths[i] + 24.0F;
            if (i < 2) {
                this.render(context.pose(), cursor - 8.0F, y + 6.0F, 0.0F);
            }
        }
        updateAmount(width, height);
    }
}
