package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.SvgTexture;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ChestOpenTracker;
import su.catlean.client.services.ServerInfoService;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Render2D;

/** Horizontal LOVEGIRLS watermark using the native HUD plate, font and icon queues. */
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
      String fps = ChestOpenTracker.INSTANCE.getValue() + " FPS";
      String ping = ServerInfoService.defaultImpl(ServerInfoService.INSTANCE, null, 1, null) + " ms";
      String tps = ServerInfoService.INSTANCE.getAmount2() + " TPS";

      float fpsWidth = Fonts.getFontRenderer().computeAmount(fps);
      float pingWidth = Fonts.getFontRenderer().computeAmount(ping);
      float tpsWidth = Fonts.getFontRenderer().computeAmount(tps);
      float gap = 8.0F;
      float width = 52.0F + fpsWidth + gap + pingWidth + gap + tpsWidth + 7.0F;

      // Native HUD plate: its translucent gradient is rendered in the same pass as other widgets.
      Widget.defaultImpl(this, context.pose(), x, y, width, HEIGHT, 0.0F, false, 96, null);

      if (MinecraftHolder.getLocalPlayer() != null) {
         var skin = ((AbstractClientPlayer)MinecraftHolder.getLocalPlayer()).getSkin().body().texturePath();
         Render2D.defaultImpl(Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
            x + 4.0F, y + 4.0F, 18.0F, 18.0F, Color.WHITE,
            null, null, null, 0.125F, 0.125F, 0.25F, 0.25F, false, 17280, null);
         Render2D.defaultImpl(Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
            x + 3.0F, y + 3.0F, 20.0F, 20.0F, Color.WHITE,
            null, null, null, 0.625F, 0.125F, 0.75F, 0.25F, false, 17280, null);
      }

      Widget.defaultImpl(this, this.getSvgTexture2(), context.pose(),
         x + 27.0F, y + 4.0F, 18.0F, 18.0F, 0.0F, 64, null);

      float textY = y + 9.0F;
      float statsX = x + 50.0F;
      this.render(context, fps, statsX, textY, ThemeManager.INSTANCE.getColor7());
      float pingX = statsX + fpsWidth + gap;
      this.render(context, ping, pingX, textY, ThemeManager.INSTANCE.getColor7());
      float tpsX = pingX + pingWidth + gap;
      this.render(context, tps, tpsX, textY, ThemeManager.INSTANCE.getColor7());

      updateAmount(width, HEIGHT);
   }
}
