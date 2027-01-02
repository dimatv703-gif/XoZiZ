package su.catlean.client.features.ui.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.BoxPass;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;

/** Static two-line LOVEGIRLS identity widget. */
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
        float width = Math.max(brandWidth, editionWidth) + 27.0F;
        float height = 29.0F;

        // Keep the widget completely stationary: no per-frame scale/pulse animation.
        Widget.defaultImpl(this, context.pose(), x, y, width, height, 0.0F, false, 96, null);

        // A compact purple diamond/sparkle mark to the left of the two-line wordmark.
        BoxPass.render(x + 5.0F, y + 7.0F, 9.0F, 9.0F, 2.0F,
                ThemeManager.INSTANCE.getColor2(), ThemeManager.INSTANCE.getColor3(),
                ThemeManager.INSTANCE.getColor3(), ThemeManager.INSTANCE.getColor2(),
                context.pose(), 0.0F, ThemeManager.INSTANCE.getColor2());

        this.render(context, BRAND, x + 19.0F, y + 2.0F, ThemeManager.INSTANCE.getColor7());
        this.render(context, EDITION, x + 19.0F, y + 16.0F, ThemeManager.INSTANCE.getColor2());

        updateAmount(width, height);
    }
}
