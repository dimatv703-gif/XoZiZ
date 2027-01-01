package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.BoxPass;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ChestOpenTracker;
import su.catlean.client.services.ServerInfoService;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Render2D;

/** Compact player watermark and live performance/server statistics. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();

   private static final float WIDTH = 154.0F;
   private static final float HEIGHT = 34.0F;

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      float x = getAmount3();
      float y = getAmount4();
      Color accent = ThemeManager.INSTANCE.computeColor(0);
      Color background = ThemeManager.INSTANCE.getColor5();

      BoxPass.render(
         x, y, WIDTH, HEIGHT, 5.0F,
         background, background, background, background,
         context.pose(), 1.5F, accent
      );

      if (MinecraftHolder.getLocalPlayer() != null) {
         var skin = ((AbstractClientPlayer)MinecraftHolder.getLocalPlayer()).getSkin().body().texturePath();
         Render2D.defaultImpl(
            Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
            x + 5.0F, y + 5.0F, 22.0F, 22.0F,
            Color.WHITE, null, null, null,
            0.125F, 0.125F, 0.25F, 0.25F,
            false, 17280, null
         );
         Render2D.defaultImpl(
            Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
            x + 4.0F, y + 4.0F, 24.0F, 24.0F,
            Color.WHITE, null, null, null,
            0.625F, 0.125F, 0.75F, 0.25F,
            false, 17280, null
         );
      }

      Fonts.getFontRenderer().render(context, "zizaClient", x + 33.0F, y + 4.0F, ThemeManager.INSTANCE.getColor7());
      Fonts.getFontRenderer4().render(context, "BETA", x + 33.0F, y + 17.0F, accent);

      String fps = ChestOpenTracker.INSTANCE.getValue() + " FPS";
      String ping = ServerInfoService.defaultImpl(ServerInfoService.INSTANCE, null, 1, null) + " ms";
      String tps = ServerInfoService.INSTANCE.getAmount2() + " TPS";
      float statsX = x + 83.0F;
      Fonts.getFontRenderer4().render(context, fps, statsX, y + 5.0F, ThemeManager.INSTANCE.getColor7());
      Fonts.getFontRenderer4().render(context, ping, statsX, y + 14.0F, ThemeManager.INSTANCE.getColor7());
      Fonts.getFontRenderer4().render(context, tps, statsX, y + 23.0F, ThemeManager.INSTANCE.getColor7());

      updateAmount(WIDTH, HEIGHT);
   }
}
