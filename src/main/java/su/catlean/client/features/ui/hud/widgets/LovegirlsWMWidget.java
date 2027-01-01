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

/** Compact horizontal player watermark with a pink butterfly and live statistics. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();

   private static final float HEIGHT = 26.0F;
   private static final Color BUTTERFLY_PINK = new Color(255, 112, 194);

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
      this.getSvgTexture2().setValue(18);
      this.getSvgTexture2().setValue2(18);
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      float x = getAmount3();
      float y = getAmount4();
      Color accent = ThemeManager.INSTANCE.computeColor(0);
      Color text = ThemeManager.INSTANCE.getColor7();

      String fps = ChestOpenTracker.INSTANCE.getValue() + " FPS";
      String ping = ServerInfoService.defaultImpl(ServerInfoService.INSTANCE, null, 1, null) + " ms";
      String tps = ServerInfoService.INSTANCE.getAmount2() + " TPS";

      float statsX = x + 53.0F;
      float fpsWidth = Fonts.getFontRenderer4().computeAmount(fps);
      float pingWidth = Fonts.getFontRenderer4().computeAmount(ping);
      float tpsWidth = Fonts.getFontRenderer4().computeAmount(tps);
      float gap = 10.0F;
      float width = 53.0F + fpsWidth + gap + pingWidth + gap + tpsWidth + 7.0F;

      // Use the same translucent gradient plate as the standard HUD widgets.
      Widget.defaultImpl(this, context.pose(), x, y, width, HEIGHT, 0.0F, false, 96, null);
      // A single outline pass keeps the render path simple and avoids layered shader passes.
      BoxPass.render(
         x, y, width, HEIGHT, 6.0F,
         ThemeManager.INSTANCE.getColor5(), ThemeManager.INSTANCE.getColor5(),
         ThemeManager.INSTANCE.getColor5(), ThemeManager.INSTANCE.getColor5(),
         context.pose(), 2.0F, accent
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
         x + 29.0F, y + 4.0F, 0.0F, 0.0F,
         BUTTERFLY_PINK, null, 0.0F, 216, null
      );

      float textY = y + 9.0F;
      Fonts.getFontRenderer4().render(context, fps, statsX, textY, text);
      float pingX = statsX + fpsWidth + gap;
      Fonts.getFontRenderer4().render(context, ping, pingX, textY, text);
      float tpsX = pingX + pingWidth + gap;
      Fonts.getFontRenderer4().render(context, tps, tpsX, textY, text);

      updateAmount(width, HEIGHT);
   }
}
