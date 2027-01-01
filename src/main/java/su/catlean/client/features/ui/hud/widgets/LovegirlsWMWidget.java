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

/** Compact LOVEGIRLS watermark, sized to match the original HUD watermark. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();
   private static final SvgTexture AVATAR = new SvgTexture("lovegirls-avatar", 96, 96);

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      if (MinecraftHolder.getLocalPlayer() == null) {
         updateAmount(180.0F, 28.0F);
         return;
      }

      String nick = MinecraftHolder.getLocalPlayer().getGameProfile().name();
      ServerData server = MinecraftHolder.getClientPacketListener() == null
         ? null : MinecraftHolder.getClientPacketListener().getServerData();
      String ip = server != null && server.ip != null ? server.ip : "singleplayer";
      if (nick.length() > 16) nick = nick.substring(0, 13) + "...";
      if (ip.length() > 24) ip = ip.substring(0, 21) + "...";

      float x = getAmount3();
      float y = getAmount4();
      float avatarSize = 28.0F;
      float titleWidth = Fonts.getFontRenderer().computeAmount("LOVEGIRLS BETA");
      float infoWidth = Fonts.getFontRenderer().computeAmount(nick + "  " + ip);
      float width = Math.max(avatarSize + 12.0F + titleWidth + 8.0F,
         avatarSize + 12.0F + infoWidth + 8.0F);
      width = Math.max(180.0F, Math.min(290.0F, width));

      Color accent = ThemeManager.INSTANCE.computeColor(0);
      Color secondary = ThemeManager.INSTANCE.getColor3();
      Color text = ThemeManager.INSTANCE.getColor7();
      Color muted = ThemeManager.INSTANCE.getColor8();
      Color panel = ThemeManager.INSTANCE.getColor5();
      Color outline = ThemeManager.INSTANCE.getColor6();

      // A single compact plate, no full-screen blur and no oversized avatar frame.
      fill(context, x + 1, y + 1, width, 27, withAlpha(accent, 115));
      fill(context, x, y, width, 27, withAlpha(outline, 255));
      fill(context, x + 1, y + 1, width - 2, 25, withAlpha(panel, 255));

      // Small anime portrait, deliberately the same 28px footprint as the old skin icon.
      AVATAR.applyCeil((Matrix3x2f)context.pose(), x, y, avatarSize, avatarSize, secondary, accent, 1.0F);

      float tx = x + 34.0F;
      this.render(context, "LOVEGIRLS", tx, y + 2.0F, text);
      float betaX = tx + Fonts.getFontRenderer().computeAmount("LOVEGIRLS") + 5.0F;
      this.render(context, "BETA", betaX, y + 2.0F, accent);

      // Compact info line; labels and values are kept on one baseline for readability.
      this.render(context, nick, tx, y + 15.0F, text);
      float separatorX = tx + Fonts.getFontRenderer().computeAmount(nick) + 5.0F;
      this.render(context, "•", separatorX, y + 15.0F, secondary);
      this.render(context, ip, separatorX + 8.0F, y + 15.0F, muted);

      // Tiny pixel hearts replace the oversized floating decorations from the mockup.
      drawHeart(context, x + width - 11.0F, y + 3.0F, 1.5F, accent);
      drawHeart(context, x + 30.0F, y - 2.0F, 1.0F, secondary);

      updateAmount(width + 1.0F, 28.0F);
   }

   private static void fill(GuiGraphicsExtractor g, float x, float y, float w, float h, Color c) {
      g.fill((int)x, (int)y, (int)(x + w), (int)(y + h), c.getRGB());
   }

   private static Color withAlpha(Color c, int alpha) {
      return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
   }

   private static void drawHeart(GuiGraphicsExtractor g, float x, float y, float s, Color c) {
      fill(g, x + s, y, s * 2, s, c);
      fill(g, x + s * 4, y, s * 2, s, c);
      fill(g, x, y + s, s * 7, s, c);
      fill(g, x + s, y + s * 2, s * 5, s, c);
      fill(g, x + s * 2, y + s * 3, s * 3, s, c);
      fill(g, x + s * 3, y + s * 4, s, s, c);
   }
}
