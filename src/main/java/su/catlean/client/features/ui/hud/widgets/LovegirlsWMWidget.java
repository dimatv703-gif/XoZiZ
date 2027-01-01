package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.SvgTexture;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;

/** Anime / pixel-art LOVEGIRLS watermark, fully integrated into the HUD. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();
   private static final SvgTexture AVATAR = new SvgTexture("lovegirls-avatar", 96, 96);

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      if (MinecraftHolder.getLocalPlayer() == null) {
         updateAmount(350.0F, 108.0F);
         return;
      }

      String playerName = MinecraftHolder.getLocalPlayer().getGameProfile().name();
      ServerData server = MinecraftHolder.getClientPacketListener() == null
         ? null : MinecraftHolder.getClientPacketListener().getServerData();
      String serverAddress = server != null && server.ip != null ? server.ip : "singleplayer";
      if (serverAddress.length() > 30) serverAddress = serverAddress.substring(0, 27) + "...";
      if (playerName.length() > 18) playerName = playerName.substring(0, 15) + "...";

      float x = getAmount3();
      float y = getAmount4();
      float width = Math.max(330.0F, Math.max(
         112.0F + Fonts.getFontRenderer().computeAmount(serverAddress),
         112.0F + Fonts.getFontRenderer().computeAmount(playerName)
      ));
      width = Math.min(width, 390.0F);
      float height = 108.0F;

      Color primary = ThemeManager.INSTANCE.getColor2();
      Color secondary = ThemeManager.INSTANCE.getColor3();
      Color accent = ThemeManager.INSTANCE.computeColor(0);
      Color text = ThemeManager.INSTANCE.getColor7();
      Color muted = ThemeManager.INSTANCE.getColor8();
      Color base = ThemeManager.INSTANCE.getColor5();
      Color edge = ThemeManager.INSTANCE.getColor6();

      // Layered, opaque plates: intentionally no global-screen blur texture.
      fill(context, x + 3, y + 4, width, height, withAlpha(accent, 95));
      fill(context, x, y, width, height, withAlpha(edge, 255));
      fill(context, x + 2, y + 2, width - 4, height - 4, withAlpha(base, 248));
      fill(context, x + 7, y + 7, 91, 94, withAlpha(secondary, 210));
      fill(context, x + 9, y + 9, 87, 90, withAlpha(base, 255));

      // Anime pixel portrait, recolored by the active theme at render time.
      AVATAR.applyCeil((Matrix3x2f)context.pose(), x + 8, y + 8, 88, 88, primary, secondary, 1.0F);

      float textX = x + 108;
      fill(context, textX - 4, y + 9, width - 121, 31, withAlpha(edge, 235));
      fill(context, textX - 2, y + 11, width - 125, 27, withAlpha(base, 255));

      Fonts.getFontRenderer6().render(context, "LOVEGIRLS", textX + 5, y + 14, text);
      float betaX = textX + 5 + Fonts.getFontRenderer6().computeAmount("LOVEGIRLS") + 7;
      Fonts.getFontRenderer().render(context, "BETA", betaX, y + 17, accent);
      Fonts.getFontRenderer6().render(context, "MINECRAFT CLIENT", textX + 8, y + 34, secondary);

      // Pixel hearts and sparkles around the header.
      drawHeart(context, x + width - 28, y + 10, 3, accent);
      drawHeart(context, x + 93, y + 2, 2, secondary);
      drawStar(context, x + width - 16, y + 48, 3, primary);
      drawStar(context, x + 96, y + 84, 2, accent);

      float infoY = y + 49;
      fill(context, textX - 4, infoY, width - 121, 49, withAlpha(edge, 235));
      fill(context, textX - 2, infoY + 2, width - 125, 45, withAlpha(base, 255));

      // Small pixel glyphs act as labels, avoiding dependence on font icons.
      drawPerson(context, textX + 7, infoY + 10, secondary);
      Fonts.getFontRenderer().render(context, "NICK:", textX + 25, infoY + 10, muted);
      Fonts.getFontRenderer().render(context, playerName, textX + 72, infoY + 10, text);
      fill(context, textX + 7, infoY + 23, width - 137, 1, withAlpha(edge, 220));
      drawServer(context, textX + 7, infoY + 30, accent);
      Fonts.getFontRenderer().render(context, "SERVER:", textX + 25, infoY + 30, muted);
      Fonts.getFontRenderer().render(context, serverAddress, textX + 72, infoY + 30, text);

      updateAmount(width + 3, height + 4);
   }

   private static void fill(GuiGraphicsExtractor context, float x, float y, float width, float height, Color color) {
      context.fill((int)x, (int)y, (int)(x + width), (int)(y + height), color.getRGB());
   }

   private static Color withAlpha(Color color, int alpha) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
   }

   private static void drawHeart(GuiGraphicsExtractor g, float x, float y, int s, Color c) {
      fill(g, x + s, y, s * 2, s, c);
      fill(g, x + s * 4, y, s * 2, s, c);
      fill(g, x, y + s, s * 7, s, c);
      fill(g, x + s, y + s * 2, s * 5, s, c);
      fill(g, x + s * 2, y + s * 3, s * 3, s, c);
      fill(g, x + s * 3, y + s * 4, s, s, c);
   }

   private static void drawStar(GuiGraphicsExtractor g, float x, float y, int s, Color c) {
      fill(g, x + s, y, s, s * 3, c);
      fill(g, x, y + s, s * 3, s, c);
      fill(g, x + s, y + s, s, s, c);
   }

   private static void drawPerson(GuiGraphicsExtractor g, float x, float y, Color c) {
      fill(g, x + 3, y, 5, 5, c);
      fill(g, x + 1, y + 6, 9, 7, c);
   }

   private static void drawServer(GuiGraphicsExtractor g, float x, float y, Color c) {
      fill(g, x, y, 11, 3, c);
      fill(g, x, y + 5, 11, 3, c);
      fill(g, x, y + 10, 11, 3, c);
      fill(g, x + 2, y + 1, 2, 1, withAlpha(ThemeManager.INSTANCE.getColor5(), 255));
      fill(g, x + 2, y + 6, 2, 1, withAlpha(ThemeManager.INSTANCE.getColor5(), 255));
      fill(g, x + 2, y + 11, 2, 1, withAlpha(ThemeManager.INSTANCE.getColor5(), 255));
   }
}
