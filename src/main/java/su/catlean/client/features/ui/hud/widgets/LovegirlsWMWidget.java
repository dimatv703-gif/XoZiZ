package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Identifiers;
import su.catlean.utils.render.Render2D;

/** The supplied LOVEGIRLS artwork with live player/server text layered on top. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();

   // Use a compact but readable HUD size: larger than the original 28px strip,
   // while keeping the complete artwork comfortably away from half-screen width.
   private static final float IMAGE_WIDTH = 96.0F;
   private static final float IMAGE_HEIGHT = 48.0F;
   private static final float SOURCE_WIDTH = 444.0F;
   private static final float SOURCE_HEIGHT = 222.0F;

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      if (MinecraftHolder.getLocalPlayer() == null) {
         updateAmount(IMAGE_WIDTH, IMAGE_HEIGHT);
         return;
      }

      String nick = MinecraftHolder.getLocalPlayer().getGameProfile().name();
      ServerData server = MinecraftHolder.getClientPacketListener() == null
         ? null : MinecraftHolder.getClientPacketListener().getServerData();
      String ip = server != null && server.ip != null ? server.ip : "singleplayer";

      float x = getAmount3();
      float y = getAmount4();

      Render2D.defaultImpl(
         Render2D.INSTANCE,
         (Matrix3x2f)context.pose(),
         Identifiers.computeIdentifier("catlean", "textures/gui/lovegirls-watermark.png"),
         x, y, IMAGE_WIDTH, IMAGE_HEIGHT,
         Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE,
         0.0F, 0.0F, 1.0F, 1.0F,
         false, 0, null
      );

      // Coordinates are based on the supplied 444x222 artwork:
      // value fields start at x≈190; text baselines align to the two rows.
      float scaleX = IMAGE_WIDTH / SOURCE_WIDTH;
      float scaleY = IMAGE_HEIGHT / SOURCE_HEIGHT;
      float valueX = x + 190.0F * scaleX;
      float nickY = y + 140.0F * scaleY;
      float ipY = y + 168.0F * scaleY;

      // Match the pixel-style client-title font used by the original watermark.
      Color text = ThemeManager.INSTANCE.getColor7();
      Fonts.getFontRenderer6().render(context, nick, valueX, nickY, text);
      Fonts.getFontRenderer6().render(context, ip, valueX, ipY, text);

      updateAmount(IMAGE_WIDTH, IMAGE_HEIGHT);
   }
}
