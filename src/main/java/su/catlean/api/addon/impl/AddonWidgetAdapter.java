package su.catlean.api.addon.impl;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.NotNull;
import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.client.features.ui.hud.Widget;
import su.catlean.client.render.BoxPass;
import su.catlean.client.render.ShaderProgramWrapper;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ThemeManager;

public final class AddonWidgetAdapter extends Widget {
   @NotNull private final AddonWidget addon;
   @NotNull private final ShaderProgramWrapper shaderProgramWrapper;

   public AddonWidgetAdapter(AddonWidget addon) {
      super(addon.getId());
      this.addon = addon;
      this.shaderProgramWrapper = new ShaderProgramWrapper(this, this.addon.getSettings());
   }

   @Override public void render(GuiGraphicsExtractor context) {
      this.shaderProgramWrapper.update();
      this.addon.render(new AddonWidgetContextImpl(this, context));
      this.shaderProgramWrapper.update2();
   }

   public void renderPlain(GuiGraphicsExtractor context, String text) { this.renderPlainText(context, text); }
   public void renderPlainFit(GuiGraphicsExtractor context, String text) { this.renderPlainTextFit(context, text); }
   public void renderWithLeadingIcon(GuiGraphicsExtractor context, String icon, String text) { this.renderPlainTextWithLeadingIcon(context, icon, text); }

   public void renderWithEqualizer(GuiGraphicsExtractor context, String text, int frame) {
      float x = this.getAmount3();
      float y = this.getAmount4();
      float textWidth = Fonts.getFontRenderer().computeAmount(text);
      float width = 25.0F + textWidth;
      Widget.defaultImpl(this, context.pose(), x, y, width, 13.0F, 0.0F, false, 96, null);

      Color bars = ThemeManager.INSTANCE.computeColor(0);
      int normalizedFrame = Math.floorMod(frame, 4);
      float[] heights = switch (normalizedFrame) {
         case 0 -> new float[]{3.0F, 7.0F, 4.0F, 10.0F};
         case 1 -> new float[]{7.0F, 3.0F, 10.0F, 4.0F};
         case 2 -> new float[]{10.0F, 4.0F, 3.0F, 7.0F};
         default -> new float[]{4.0F, 10.0F, 7.0F, 3.0F};
      };
      for (int i = 0; i < heights.length; i++) {
         float barHeight = heights[i];
         float barX = x + 3.0F + i * 4.0F;
         BoxPass.render(barX, y + 6.5F - barHeight * 0.5F, 2.0F, barHeight, 1.0F,
            bars, bars, bars, bars, context.pose(), 0.0F, bars);
      }
      this.render(context, text, x + 22.0F, y + 1.0F, ThemeManager.INSTANCE.getColor7());
      this.updateAmount(width, 13.0F);
   }

   @Override public void update() {
      this.shaderProgramWrapper.update();
      this.addon.update();
      this.shaderProgramWrapper.update2();
   }

   public static void updateAddonWidgetAdapter(AddonWidgetAdapter adapter, float width, float height) {
      adapter.updateAmount(width, height);
   }
}