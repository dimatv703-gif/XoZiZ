package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Identifiers;
import su.catlean.utils.render.Render2D;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;

/** The supplied LOVEGIRLS artwork with live player/server text layered on top. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();
   private static final float IMAGE_WIDTH = 240.0F;
   private static final float IMAGE_HEIGHT = 120.0F;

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

      // Draw the exact supplied transparent artwork as one texture. White tint
      // preserves its original pixels and transparency.
      Render2D.defaultImpl(
         Render2D.INSTANCE,
         (Matrix3x2f)context.pose(),
         Identifiers.computeIdentifier("catlean", "textures/gui/lovegirls-watermark.png"),
         x, y, IMAGE_WIDTH, IMAGE_HEIGHT,
         Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE,
         0.0F, 0.0F, 1.0F, 1.0F,
         false, 0, null
      );

      // Values are aligned to the empty value areas in the two printed labels.
      // Positions scale with the image so they stay aligned at every GUI scale.
      float scale = IMAGE_WIDTH / 1774.0F;
      float valueX = x + 745.0F * scale;
      float nickY = y + 553.0F * scale;
      float ipY = y + 662.0F * scale;

      // A subtle theme-aware text shadow keeps white values legible on the
      // dark printed panels without drawing another plate over the artwork.
      Color text = ThemeManager.INSTANCE.getColor7();
      Color shadow = new Color(0, 0, 0, 210);
      Fonts.getFontRenderer().render(context, nick, valueX + 0.7F, nickY + 0.7F, shadow);
      Fonts.getFontRenderer().render(context, nick, valueX, nickY, text);
      Fonts.getFontRenderer().render(context, ip, valueX + 0.7F, ipY + 0.7F, shadow);
      Fonts.getFontRenderer().render(context, ip, valueX, ipY, text);

      updateAmount(IMAGE_WIDTH, IMAGE_HEIGHT);
   }
}
