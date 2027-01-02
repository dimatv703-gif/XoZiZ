package su.catlean.client.features.ui.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.SvgTexture;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;

/** Small, static LOVEGIRLS watermark with a glowing vector mark. */
public final class WatermarkLVWidget extends Widget {
    public static final WatermarkLVWidget INSTANCE = new WatermarkLVWidget();
    private static final String BRAND = "LOVEGIRLS";
    private static final String EDITION = "BETA";
    private final SvgTexture decoration = new SvgTexture("watermark-lv-mark", 140, 42);

    private WatermarkLVWidget() {
        super("watermarkLV");
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        float x = getAmount3();
        float y = getAmount4();
        float width = 140.0F;
        float height = 42.0F;

        // Reduced overall HUD footprint; static SVG keeps rendering inexpensive.
        Widget.defaultImpl(this, decoration, context.pose(), x, y, width, height,
                1.0F, 0, null);

        // Bold title and smaller subtitle, both fitted inside the underline.
        Fonts.getFontRenderer5().render(context, BRAND, x + 30.0F, y + 6.0F,
                ThemeManager.INSTANCE.getColor7());
        Fonts.getFontRenderer6().render(context, EDITION, x + 30.0F, y + 22.0F,
                ThemeManager.INSTANCE.getColor2());

        updateAmount(width, height);
    }
}
