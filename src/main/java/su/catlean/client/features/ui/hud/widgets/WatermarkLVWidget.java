package su.catlean.client.features.ui.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.SvgTexture;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;

/** Static LOVEGIRLS identity matching the purple reference watermark. */
public final class WatermarkLVWidget extends Widget {
    public static final WatermarkLVWidget INSTANCE = new WatermarkLVWidget();
    private static final String BRAND = "LOVEGIRLS";
    private static final String EDITION = "BETA";
    private final SvgTexture decoration = new SvgTexture("watermark-lv-mark", 240, 64);

    private WatermarkLVWidget() {
        super("watermarkLV");
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        float x = getAmount3();
        float y = getAmount4();
        float brandWidth = Fonts.getFontRenderer().computeAmount(BRAND);
        float editionWidth = Fonts.getFontRenderer().computeAmount(EDITION);
        float width = Math.max(240.0F, brandWidth + 76.0F);
        float height = 64.0F;

        // Static vector decoration: no animation or per-frame size changes.
        Widget.defaultImpl(this, decoration, context.pose(), x, y, 240.0F, 64.0F,
                ThemeManager.INSTANCE.getColor2(), ThemeManager.INSTANCE.getColor2(),
                1.0F, 0, null);

        this.render(context, BRAND, x + 61.0F, y + 7.0F, ThemeManager.INSTANCE.getColor7());
        this.render(context, EDITION, x + 61.0F, y + 34.0F, ThemeManager.INSTANCE.getColor2());

        updateAmount(width, height);
    }
}
