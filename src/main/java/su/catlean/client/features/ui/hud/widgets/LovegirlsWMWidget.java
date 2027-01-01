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

   // Preserve the original artwork size; only adjust the text overlay positions.
   private static final float IMAGE_WIDTH = 180.0F;
   private static final float IMAGE_HEIGHT = 80.0F;
   private static final float SOURCE_WIDTH = 1728.0F;
   private static final float SOURCE_HEIGHT = 768.0F;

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

      // Keep the original text-column alignment and move both labels upward.
      float scaleX = IMAGE_WIDTH / SOURCE_WIDTH;
      float scaleY = IMAGE_HEIGHT / SOURCE_HEIGHT;
      float valueX = x + 755.0F * scaleX;
      // FontRenderer6 uses top-left coordinates.
      float nickY = y + 465.0F * scaleY;
      float ipY = y + 577.0F * scaleY;

      // Match the pixel-style client-title font used by the original watermark.
      Color text = ThemeManager.INSTANCE.getColor7();
      // Scale only the text slightly; the artwork remains at its original size.
      context.pose().pushMatrix();
      context.pose().translate(valueX, nickY);
      context.pose().scale(0.95F, 0.95F);
      Fonts.getFontRenderer6().render(context, nick, 0.0F, 0.0F, text);
      context.pose().popMatrix();

      context.pose().pushMatrix();
      context.pose().translate(valueX, ipY);
      context.pose().scale(0.95F, 0.95F);
      Fonts.getFontRenderer6().render(context, ip, 0.0F, 0.0F, text);
      context.pose().popMatrix();

      updateAmount(IMAGE_WIDTH, IMAGE_HEIGHT);
   }
}
