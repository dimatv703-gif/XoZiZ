package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ChestOpenTracker;
import su.catlean.client.services.ServerInfoService;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Render2D;

/** Slim, single-line LOVEGIRLS watermark. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();
   private static final float HEIGHT = 13.5F;
   private static final float ICON_SIZE = 9.0F;

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
      this.getSvgTexture2().setValue(11);
      this.getSvgTexture2().setValue2(11);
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
      float gap = 5.0F;
      float statsX = x + 30.0F;
      float width = 30.0F + fpsWidth + gap + pingWidth + gap + tpsWidth;

      Widget.defaultImpl(this, context.pose(), x, y, width, HEIGHT, 0.0F, false, 96, null);
      // Keep the flower and statistics centered on the same thin horizontal strip.
      Widget.defaultImpl(this, this.getSvgTexture2(), context.pose(),
         x + 16.0F, y + 2.25F, ICON_SIZE, ICON_SIZE, 0.0F, 64, null);

      float textY = y + 2.5F;
      this.render(context, fps, statsX, textY, ThemeManager.INSTANCE.getColor7());
      float pingX = statsX + fpsWidth + gap;
      this.render(context, ping, pingX, textY, ThemeManager.INSTANCE.getColor7());
      float tpsX = pingX + pingWidth + gap;
      this.render(context, tps, tpsX, textY, ThemeManager.INSTANCE.getColor7());

      updateAmount(width, HEIGHT);
   }

   /** Render the player face in the second HUD pass, matching the native player-list widget. */
   @Override
   public void render2(GuiGraphicsExtractor context) {
      if (MinecraftHolder.getLocalPlayer() == null) {
         return;
      }

      var skin = ((AbstractClientPlayer)MinecraftHolder.getLocalPlayer()).getSkin().body().texturePath();
      float x = getAmount3();
      float y = getAmount4();
      Render2D.defaultImpl(Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
         x + 3.0F, y + 2.25F, ICON_SIZE, ICON_SIZE, Color.WHITE,
         null, null, null, 0.125F, 0.125F, 0.25F, 0.25F, false, 17280, null);
      Render2D.defaultImpl(Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
         x + 3.0F, y + 2.25F, ICON_SIZE, ICON_SIZE, Color.WHITE,
         null, null, null, 0.625F, 0.125F, 0.75F, 0.25F, false, 17280, null);
   }
}
