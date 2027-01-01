package su.catlean.client.features.ui.hud.widgets;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;
import su.catlean.utils.MinecraftHolder;

/** Compact, theme-aware alternative to the original watermark. */
public final class LovegirlsWMWidget extends Widget {
   public static final LovegirlsWMWidget INSTANCE = new LovegirlsWMWidget();

   private LovegirlsWMWidget() {
      super("lovegirls-wm");
   }

   @Override
   public void render(GuiGraphicsExtractor context) {
      if (MinecraftHolder.getLocalPlayer() == null) {
         updateAmount(174.0F, 43.0F);
         return;
      }

      String playerName = MinecraftHolder.getLocalPlayer().getGameProfile().name();
      ServerData server = MinecraftHolder.getClientPacketListener() == null
         ? null : MinecraftHolder.getClientPacketListener().getServerData();
      String serverAddress = server != null && server.ip != null ? server.ip : "singleplayer";

      // Keep the widget compact even on servers with unusually long addresses.
      if (serverAddress.length() > 25) {
         serverAddress = serverAddress.substring(0, 22) + "...";
      }

      float x = getAmount3();
      float y = getAmount4();
      float titleWidth = Fonts.getFontRenderer6().computeAmount("LOVEGIRLS")
         + Fonts.getFontRenderer().computeAmount(" BETA") + 24.0F;
      float detailsWidth = Fonts.getFontRenderer().computeAmount(playerName)
         + Fonts.getFontRenderer().computeAmount(serverAddress) + 77.0F;
      float width = Math.max(174.0F, Math.min(250.0F, Math.max(titleWidth, detailsWidth)));
      float height = 43.0F;

      Color accent = ThemeManager.INSTANCE.computeColor(0);
      Color secondary = ThemeManager.INSTANCE.computeColor(120);
      Color text = ThemeManager.INSTANCE.getColor7();
      Color muted = ThemeManager.INSTANCE.getColor8();

      // Native HUD plate renderer: theme blur and outline are inherited from
      // the active client theme and update automatically when it changes.
      Widget.defaultImpl(this, context.pose(), x, y, width, height, 0.0F, false, 96, null);

      float titleX = x + 9.0F;
      Fonts.getFontRenderer6().render(context, "LOVEGIRLS", titleX, y + 5.0F, text);
      float betaX = titleX + Fonts.getFontRenderer6().computeAmount("LOVEGIRLS") + 5.0F;
      Fonts.getFontRenderer().render(context, "BETA", betaX, y + 6.0F, accent);
      Fonts.getFontRenderer6().render(context, "✦", x + width - 14.0F, y + 5.0F, secondary);

      Fonts.getFontRenderer().render(context, "NICK", x + 9.0F, y + 23.0F, muted);
      Fonts.getFontRenderer().render(context, playerName, x + 39.0F, y + 23.0F, text);

      Fonts.getFontRenderer().render(context, "SERVER", x + 9.0F, y + 34.0F, muted);
      Fonts.getFontRenderer().render(context, serverAddress, x + 48.0F, y + 34.0F, text);

      updateAmount(width, height);
   }
}
