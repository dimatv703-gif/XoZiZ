package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Matrix3x2f;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Render2D;

/**
 * Alternate LOVEGIRLS-styled watermark. The original WatermarkWidget remains
 * available; this widget is independently toggleable from the HUD editor.
 */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      if (MinecraftHolder.getLocalPlayer() == null) return;

      String playerName = MinecraftHolder.getLocalPlayer().getGameProfile().name();
      ServerData server = MinecraftHolder.getClientPacketListener() == null
         ? null : MinecraftHolder.getClientPacketListener().getServerData();
      String serverAddress = server != null && server.ip != null ? server.ip : "singleplayer";

      float x = getAmount3();
      float y = getAmount4();
      float titleWidth = Fonts.getFontRenderer6().computeAmount("LOVEGIRLS")
         + Fonts.getFontRenderer().computeAmount(" BETA") + 22.0F;
      float infoWidth = Fonts.getFontRenderer().computeAmount(playerName)
         + Fonts.getFontRenderer().computeAmount(serverAddress) + 100.0F;
      float width = Math.max(250.0F, Math.max(titleWidth, infoWidth));
      float panelX = x + 34.0F;
      float panelWidth = width - 34.0F;

      Color primary = ThemeManager.INSTANCE.getColor2();
      Color secondary = ThemeManager.INSTANCE.getColor3();
      Color accent = ThemeManager.INSTANCE.computeColor(0);
      Color text = ThemeManager.INSTANCE.getColor7();
      Color muted = ThemeManager.INSTANCE.getColor8();

      // Two softly animated theme panels; all fills and outlines follow the
      // active client theme rather than hard-coded reference colors.
      Widget.defaultImpl(this, context.pose(), panelX, y + 1.0F, panelWidth, 27.0F, 0.0F, false, 96, null);
      Widget.defaultImpl(this, context.pose(), panelX, y + 30.0F, panelWidth, 38.0F, 0.0F, false, 96, null);

      // Theme-colored decorative pixel accents.
      Fonts.getFontRenderer6().render(context, "♥", x + 3.0F, y + 8.0F, accent);
      Fonts.getFontRenderer6().render(context, "✦", x + 24.0F, y - 2.0F, secondary);
      Fonts.getFontRenderer6().render(context, "♥", x + width - 17.0F, y + 22.0F, primary);
      Fonts.getFontRenderer6().render(context, "✧", x + width - 8.0F, y + 48.0F, accent);

      // Player skin head, using the same native HUD texture path as the
      // existing watermark widget.
      context.pose().pushMatrix();
      Render2D.defaultImpl(
         Render2D.INSTANCE,
         (Matrix3x2f)context.pose(),
         ((AbstractClientPlayer)MinecraftHolder.getLocalPlayer()).getSkin().body().texturePath(),
         x + 2.0F, y + 5.0F, 32.0F, 32.0F,
         Color.WHITE, null, null, null,
         0.125F, 0.125F, 0.25F, 0.25F,
         false, 17280, null
      );
      context.pose().popMatrix();

      float titleX = panelX + 13.0F;
      Fonts.getFontRenderer6().render(context, "LOVEGIRLS", titleX, y + 7.0F, text);
      float betaX = titleX + Fonts.getFontRenderer6().computeAmount("LOVEGIRLS") + 8.0F;
      Fonts.getFontRenderer().render(context, "BETA", betaX, y + 8.0F, accent);

      // Subheading mirrors the reference without introducing another badge.
      Fonts.getFontRenderer6().render(context, "MINECRAFT CLIENT", titleX + 3.0F, y + 21.0F, muted);

      float labelX = panelX + 14.0F;
      float valueX = labelX + 55.0F;
      Fonts.getFontRenderer().render(context, "NICK:", labelX, y + 39.0F, muted);
      Fonts.getFontRenderer().render(context, playerName, valueX, y + 39.0F, text);
      Fonts.getFontRenderer().render(context, "SERVER:", labelX, y + 55.0F, muted);
      Fonts.getFontRenderer().render(context, serverAddress, valueX, y + 55.0F, text);

      // Compact pixel separators and stars use the selected theme colors.
      Widget.defaultImpl(this, context.pose(), labelX - 1.0F, y + 53.0F,
         panelWidth - 26.0F, 0.0F, 0.0F, false, 96, null);

      updateAmount(width, 70.0F);
   }
}
