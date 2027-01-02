package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;

/** Minimal LOVEGIRLS brand watermark with a high-resolution vector mark. */
public final class WatermarkWidget extends Widget {
   public static final WatermarkWidget INSTANCE = new WatermarkWidget();

   private static final Color WHITE = new Color(248, 242, 255);
   private static final Color VIOLET = new Color(190, 92, 255);

   private WatermarkWidget() {
      super("watermark-widget");
      // SVG is rasterized at the active GUI scale with antialiasing by SvgTexture.
      getSvgTexture2().setValue(320);
      getSvgTexture2().setValue2(72);
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      float x = getAmount3();
      float y = getAmount4();

      // The SVG contains only the star mark and its fine curved underline.
      Widget.defaultImpl(this, getSvgTexture2(), context.pose(),
            x, y, 320.0F, 72.0F, 1.0F, 64, null);

      this.render(context, "LOVEGIRLS", x + 57.0F, y + 9.0F, WHITE);
      this.render(context, "BETA", x + 57.0F, y + 32.0F, VIOLET);

      updateAmount(320.0F, 72.0F);
   }

   @Override
   public void render2(GuiGraphicsExtractor context) {
      // Keep the title crisp and slightly brighter than the secondary label.
      Fonts.getFontRenderer6().render(context, "LOVEGIRLS",
            getAmount3() + 57.0F, getAmount4() + 8.0F, 10);
   }
}
