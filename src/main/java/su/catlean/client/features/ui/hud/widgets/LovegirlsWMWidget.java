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

/** Compact horizontal watermark using the same translucent surface as regular HUD widgets. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();

   private static final float HEIGHT = 24.0F;
   private static final float STAT_GAP = 7.0F;
   private static final Color BUTTERFLY_PINK = new Color(255, 112, 194);
   private final SvgTexture butterfly = new SvgTexture("lovegirls-wm", 16, 16);

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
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

      float statsWidth = Fonts.getFontRenderer4().computeAmount(fps)
         + Fonts.getFontRenderer4().computeAmount(ping)
         + Fonts.getFontRenderer4().computeAmount(tps)
         + STAT_GAP * 2.0F;
      float width = 4.0F + 20.0F + 4.0F + 16.0F + 6.0F + statsWidth + 5.0F;

      // Match the standard HUD widget surface and its translucent grey fill.
      Widget.defaultImpl(this, context.pose(), x, y, width, HEIGHT, 0.0F, false, 96, null);

      // Three progressively sharper borders create a visible neon halo.
      Color clear = new Color(0, 0, 0, 0);
      BoxPass.render(x - 1.5F, y - 1.5F, width + 3.0F, HEIGHT + 3.0F, 8.5F,
         clear, clear, clear, clear, context.pose(), 6.0F, withAlpha(accent, 34));
      BoxPass.render(x - 0.8F, y - 0.8F, width + 1.6F, HEIGHT + 1.6F, 8.0F,
         clear, clear, clear, clear, context.pose(), 4.5F, withAlpha(accent, 78));
      BoxPass.render(x, y, width, HEIGHT, 7.0F,
         clear, clear, clear, clear, context.pose(), 3.0F, withAlpha(accent, 220));

      if (MinecraftHolder.getLocalPlayer() != null) {
         var skin = ((AbstractClientPlayer)MinecraftHolder.getLocalPlayer()).getSkin().body().texturePath();
         Render2D.defaultImpl(
            Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
            x + 5.0F, y + 3.0F, 18.0F, 18.0F,
            Color.WHITE, null, null, null,
            0.125F, 0.125F, 0.25F, 0.25F,
            false, 17280, null
         );
         Render2D.defaultImpl(
            Render2D.INSTANCE, (Matrix3x2f)context.pose(), skin,
            x + 4.0F, y + 2.0F, 20.0F, 20.0F,
            Color.WHITE, null, null, null,
            0.625F, 0.125F, 0.75F, 0.25F,
            false, 17280, null
         );
      }

      SvgTexture.defaultImpl(
         butterfly, (Matrix3x2f)context.pose(),
         x + 28.0F, y + 4.0F, 16.0F, 16.0F,
         BUTTERFLY_PINK, null, 1.0F, 0, null
      );

      float textX = x + 50.0F;
      float textY = y + 8.0F;
      Fonts.getFontRenderer4().render(context, fps, textX, textY, text);
      textX += Fonts.getFontRenderer4().computeAmount(fps) + STAT_GAP;
      Fonts.getFontRenderer4().render(context, ping, textX, textY, text);
      textX += Fonts.getFontRenderer4().computeAmount(ping) + STAT_GAP;
      Fonts.getFontRenderer4().render(context, tps, textX, textY, text);

      updateAmount(width + 3.0F, HEIGHT + 3.0F);
   }

   private static Color withAlpha(Color color, int alpha) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
   }
}
