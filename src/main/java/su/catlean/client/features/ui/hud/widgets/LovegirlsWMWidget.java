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

   // Keep the full artwork large enough for both live values to fit inside their
   // printed rows, while remaining a compact HUD element.
   private static final float IMAGE_WIDTH = 180.0F;
   private static final float IMAGE_HEIGHT = 193.8F;
   private static final float SOURCE_WIDTH = 444.0F;
   private static final float SOURCE_HEIGHT = 478.0F;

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

      // Coordinates follow the empty value columns in the original 1728x768 art.
      // Both values now sit within their own dark rounded rows.
      float scaleX = IMAGE_WIDTH / SOURCE_WIDTH;
      float scaleY = IMAGE_HEIGHT / SOURCE_HEIGHT;
      float valueX = x + 190.0F * scaleX;
      // Coordinates are relative to the actual 444x478 PNG, not the old
      // incorrectly assumed landscape dimensions. FontRenderer6 uses top-left.
      float nickY = y + 335.0F * scaleY;
      float ipY = y + 402.0F * scaleY;

      // Match the pixel-style client-title font used by the original watermark.
      Color text = ThemeManager.INSTANCE.getColor7();
      Fonts.getFontRenderer6().render(context, nick, valueX, nickY, text);
      Fonts.getFontRenderer6().render(context, ip, valueX, ipY, text);

      updateAmount(IMAGE_WIDTH, IMAGE_HEIGHT);
   }
}
