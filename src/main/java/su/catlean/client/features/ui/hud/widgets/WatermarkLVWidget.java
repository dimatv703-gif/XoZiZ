package su.catlean.client.features.ui.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.BoxPass;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;

/** Compact LOVEGIRLS BETA identity widget. */
public final class WatermarkLVWidget extends Widget {
    public static final WatermarkLVWidget INSTANCE = new WatermarkLVWidget();
    private static final String BRAND = "LOVEGIRLS";
    private static final String EDITION = "BETA";

    private WatermarkLVWidget() {
        super("watermarkLV");
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        float x = getAmount3();
        float y = getAmount4();
        float brandWidth = Fonts.getFontRenderer().computeAmount(BRAND);
        float editionWidth = Fonts.getFontRenderer().computeAmount(EDITION);
        float width = brandWidth + editionWidth + 31.0F;
        float height = 18.0F;

        float fade = Math.min(1.0F, Math.max(0.0F,
                (System.currentTimeMillis() % 900L) / 420.0F));
        context.pose().pushMatrix();
        context.pose().translate(x + width * 0.5F, y + height * 0.5F);
        context.pose().scale(0.92F + fade * 0.08F, 0.92F + fade * 0.08F);
        context.pose().translate(-(x + width * 0.5F), -(y + height * 0.5F));

        Widget.defaultImpl(this, context.pose(), x, y, width, height, 0.0F, false, 96, null);
        BoxPass.render(x + 5.0F, y + 5.0F, 7.0F, 7.0F, 2.0F,
                ThemeManager.INSTANCE.getColor2(), ThemeManager.INSTANCE.getColor3(),
                ThemeManager.INSTANCE.getColor3(), ThemeManager.INSTANCE.getColor2(),
                context.pose(), 0.0F, ThemeManager.INSTANCE.getColor2());
        this.render(context, BRAND, x + 17.0F, y + 3.0F, ThemeManager.INSTANCE.getColor7());
        this.render(context, EDITION, x + 17.0F + brandWidth + 5.0F, y + 3.0F,
                ThemeManager.INSTANCE.getColor2());
        context.pose().popMatrix();
        updateAmount(width, height);
    }
}
