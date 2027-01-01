package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Identifiers;
import su.catlean.utils.render.Render2D;

/** Displays the LOVEGIRLS BETA artwork without text overlays. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();

   private static final float IMAGE_WIDTH = 188.0F;
   private static final float IMAGE_HEIGHT = 80.0F;
   private static boolean filteringApplied;

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      float x = getAmount3();
      float y = getAmount4();

      var texture = Identifiers.computeIdentifier("catlean", "textures/gui/lovegirls-watermark.png");
      if (!filteringApplied) {
         MinecraftHolder.getMinecraft().getTextureManager().getTexture(texture).setFilter(true, false);
         filteringApplied = true;
      }

      Render2D.defaultImpl(
         Render2D.INSTANCE,
         (Matrix3x2f)context.pose(),
         texture,
         x, y, IMAGE_WIDTH, IMAGE_HEIGHT,
         Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE,
         0.0F, 0.0F, 1.0F, 1.0F,
         false, 0, null
      );

      updateAmount(IMAGE_WIDTH, IMAGE_HEIGHT);
   }
}