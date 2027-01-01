package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.BoxPass;
import su.catlean.client.render.SvgTexture;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ChestOpenTracker;
import su.catlean.client.services.ServerInfoService;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Render2D;

/** Horizontal player watermark with live statistics and a themed neon outline. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();

   private static final float WIDTH = 218.0F;
   private static final float HEIGHT = 26.0F;
   private static final Color BUTTERFLY_PINK = new Color(255, 112, 194);

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      float x = getAmount3();
      float y = getAmount4();
      Color accent = ThemeManager.INSTANCE.computeColor(0);
      Color background = ThemeManager.INSTANCE.getColor5();
      Color text = ThemeManager.INSTANCE.getColor7();

      BoxPass.render(
         x, y, WIDTH, HEIGHT, 7.0F,
         background, background, background, background,
         context.pose(), 1.5F, accent
      );

      if (MinecraftHolder.getLocalPlayer() != null) {
         var skin = ((AbstractClientPlayer)MinecraftHolder.getLocalPlayer()).getSkin().body().texturePath();
         Render2D.defaultImpl(
            Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
            x + 5.0F, y + 4.0F, 18.0F, 18.0F,
            Color.WHITE, null, null, null,
            0.125F, 0.125F, 0.25F, 0.25F,
            false, 17280, null
         );
         Render2D.defaultImpl(
            Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
            x + 4.0F, y + 3.0F, 20.0F, 20.0F,
            Color.WHITE, null, null, null,
            0.625F, 0.125F, 0.75F, 0.25F,
            false, 17280, null
         );
      }

      SvgTexture.defaultImpl(
         this.getSvgTexture2(), (Matrix3x2f)context.pose(),
         x + 30.0F, y + 5.0F, 0.0F, 0.0F,
         BUTTERFLY_PINK, null, 0.0F, 216, null
      );

      String fps = ChestOpenTracker.INSTANCE.getValue() + " FPS";
      String ping = ServerInfoService.defaultImpl(ServerInfoService.INSTANCE, null, 1, null) + " ms";
      String tps = ServerInfoService.INSTANCE.getAmount2() + " TPS";

      Fonts.getFontRenderer4().render(context, fps, x + 56.0F, y + 9.0F, text);
      Fonts.getFontRenderer4().render(context, ping, x + 112.0F, y + 9.0F, text);
      Fonts.getFontRenderer4().render(context, tps, x + 166.0F, y + 9.0F, text);

      updateAmount(WIDTH, HEIGHT);
   }
}
