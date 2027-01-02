package su.catlean.client.features.ui;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import su.catlean.client.features.ui.hud.WidgetEditorScreen;
import su.catlean.client.features.ui.panel.PanelScreen;
import su.catlean.client.render.TexturedQuadPass;
import su.catlean.client.render.font.Fonts;
import su.catlean.utils.MinecraftHolder;

public final class SettingsScreen extends Screen {
   @NotNull
   public static final SettingsScreen INSTANCE = new SettingsScreen();

   private SettingsScreen() {
      super(Component.nullToEmpty("LOVEGIRLS BETA Settings"));
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      super.extractRenderState(context, mouseX, mouseY, delta);
      float panelWidth = Math.min(620.0F, Math.max(280.0F, this.width * 0.78F));
      float panelHeight = Math.min(390.0F, Math.max(220.0F, this.height * 0.72F));
      float x = (this.width - panelWidth) / 2.0F;
      float y = (this.height - panelHeight) / 2.0F;

      this.quad(context, x, y, panelWidth, panelHeight,
            new Color(14, 10, 30, 218), new Color(176, 112, 255, 235), 12.0F);
      this.quad(context, x, y, panelWidth, 54.0F,
            new Color(35, 20, 61, 235), new Color(124, 77, 188, 225), 10.0F);
      Fonts.getFontRenderer9().render(context, "LOVEGIRLS BETA", x + 20.0F, y + 13.0F,
            new Color(248, 242, 255));
      Fonts.getFontRenderer5().render(context, "SETTINGS", x + 21.0F, y + 32.0F,
            new Color(173, 151, 204));

      float cardX = x + 20.0F;
      float cardY = y + 76.0F;
      float cardW = panelWidth - 40.0F;
      this.quad(context, cardX, cardY, cardW, 76.0F,
            new Color(45, 30, 67, 210), new Color(111, 81, 145, 210), 8.0F);
      Fonts.getFontRenderer10().render(context, "HUD & Widgets", cardX + 16.0F, cardY + 16.0F,
            new Color(248, 242, 255));
      Fonts.getFontRenderer5().render(context, "Position, visibility and widget options",
            cardX + 16.0F, cardY + 38.0F, new Color(169, 162, 187));
      Fonts.getFontRenderer5().render(context, "OPEN  >", cardX + cardW - 62.0F, cardY + 29.0F,
            new Color(207, 165, 255));

      cardY += 90.0F;
      this.quad(context, cardX, cardY, cardW, 76.0F,
            new Color(45, 30, 67, 210), new Color(111, 81, 145, 210), 8.0F);
      Fonts.getFontRenderer10().render(context, "Client panels", cardX + 16.0F, cardY + 16.0F,
            new Color(248, 242, 255));
      Fonts.getFontRenderer5().render(context, "Configs, macros, waypoints, proxies and friends",
            cardX + 16.0F, cardY + 38.0F, new Color(169, 162, 187));
      Fonts.getFontRenderer5().render(context, "OPEN  >", cardX + cardW - 62.0F, cardY + 29.0F,
            new Color(207, 165, 255));

      float backX = x + 20.0F;
      float backY = y + panelHeight - 48.0F;
      this.quad(context, backX, backY, 92.0F, 29.0F,
            new Color(61, 46, 81, 220), new Color(132, 105, 163, 220), 7.0F);
      Fonts.getFontRenderer10().render(context, "Back", backX + 34.0F, backY + 9.0F,
            new Color(242, 235, 250));
   }

   private void quad(GuiGraphicsExtractor context, float x, float y, float width, float height,
                     Color fill, Color outline, float radius) {
      TexturedQuadPass.defaultImpl(context.pose(), x, y, width, height, radius,
            0.0F, 0.0F, 1.0F, fill, outline, 0.0F, 0.0F, 0.0F, 14336, null);
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean unused) {
      double mouseX = click.x();
      double mouseY = click.y();
      float panelWidth = Math.min(620.0F, Math.max(280.0F, this.width * 0.78F));
      float panelHeight = Math.min(390.0F, Math.max(220.0F, this.height * 0.72F));
      float x = (this.width - panelWidth) / 2.0F;
      float y = (this.height - panelHeight) / 2.0F;
      float cardX = x + 20.0F;
      float cardW = panelWidth - 40.0F;
      if (mouseX >= cardX && mouseX <= cardX + cardW && mouseY >= y + 76.0F && mouseY <= y + 152.0F) {
         MinecraftHolder.getMinecraft().gui.setScreen(WidgetEditorScreen.INSTANCE);
         return false;
      }
      if (mouseX >= cardX && mouseX <= cardX + cardW && mouseY >= y + 166.0F && mouseY <= y + 242.0F) {
         MinecraftHolder.getMinecraft().gui.setScreen(PanelScreen.INSTANCE);
         return false;
      }
      if (mouseX >= x + 20.0F && mouseX <= x + 112.0F
            && mouseY >= y + panelHeight - 48.0F && mouseY <= y + panelHeight - 19.0F) {
         MinecraftHolder.getMinecraft().gui.setScreen(ClickGuiScreen.INSTANCE);
         return false;
      }
      return super.mouseClicked(click, unused);
   }

   public boolean keyPressed(KeyEvent input) {
      if (input.key() == 256) {
         MinecraftHolder.getMinecraft().gui.setScreen(ClickGuiScreen.INSTANCE);
         return false;
      }
      return super.keyPressed(input);
   }

   public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
   }
}
