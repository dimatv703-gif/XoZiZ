package su.catlean.client.features.ui.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.SvgTexture;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;

/** Compact, static LOVEGIRLS watermark. */
public final class WatermarkLVWidget extends Widget {
    public static final WatermarkLVWidget INSTANCE = new WatermarkLVWidget();
    private static final String BRAND = "LOVEGIRLS";
    private static final String EDITION = "BETA";
    private final SvgTexture decoration = new SvgTexture("watermark-lv-mark", 180, 54);

    private WatermarkLVWidget() {
        super("watermarkLV");
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        float x = getAmount3();
        float y = getAmount4();
        float width = 180.0F;
        float height = 54.0F;

        // Compact vector mark and underline; deliberately no animation.
        Widget.defaultImpl(this, decoration, context.pose(), x, y, width, height,
                1.0F, 0, null);

        // Use the bundled bold face at its native HUD size, not the tiny medium face.
        Fonts.getFontRenderer7().render(context, BRAND, x + 36.0F, y + 5.0F,
                ThemeManager.INSTANCE.getColor7());
        Fonts.getFontRenderer5().render(context, EDITION, x + 36.0F, y + 29.0F,
                ThemeManager.INSTANCE.getColor2());

        updateAmount(width, height);
    }
}
