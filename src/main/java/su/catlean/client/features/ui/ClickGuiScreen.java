package su.catlean.client.features.ui;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import su.catlean.utils.MinecraftHolder;
import java.util.ArrayList;
import java.util.List;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import su.catlean.api.category.Category;
import su.catlean.api.category.SubCategory;
import su.catlean.api.data.Selector;
import su.catlean.client.features.modules.Module;
import su.catlean.client.features.modules.PromoModule;
import su.catlean.client.features.modules.misc.ClientInterface;
import su.catlean.client.features.ui.clickgui.CategoryWindow;
import su.catlean.client.features.ui.clickgui.ModuleComponent;
import su.catlean.client.features.ui.clickgui.popup.PopupWindow;
import su.catlean.client.features.ui.clickgui.settings.SettingComponent;
import su.catlean.client.render.TexturedQuadPass;
import su.catlean.client.render.font.Fonts;
import su.catlean.client.services.ModuleManager;
import su.catlean.client.services.NotificationManager;
import su.catlean.client.services.OnlineUsersService;
import su.catlean.client.services.SoundManager;
import su.catlean.client.services.ThreadManager;
import su.catlean.utils.animation.Animation;
import su.catlean.utils.input.InputUtil;
import su.catlean.utils.render.Render2D;
import su.catlean.utils.render.Identifiers;

public final class ClickGuiScreen extends Screen {
   @NotNull
   public static final ClickGuiScreen INSTANCE = new ClickGuiScreen();
   private static boolean flag = true;
   @NotNull
   private static final List items;
   @Nullable
   private static PopupWindow popupWindow;
   @NotNull
   private static Animation animation;
   @NotNull
   private static Animation animation2;
   private static boolean flag2;
   private static boolean flag3;
   private static int value;
   private static int value2;
   private static int selectedCategory;
   private static float moduleScroll;
   private static float settingsScroll;
   private static String searchText = "";
   private static boolean searchFocused;
   private static ModuleComponent selectedModule;
   private static final Identifier backgroundTexture = Identifiers.computeIdentifier("catlean:textures/gui/lovegirls_background_runtime");
   private static boolean backgroundTextureLoaded;
   private static float moduleReveal = 1.0F;

   private ClickGuiScreen() {
      super(Component.nullToEmpty("LOVEGIRLS BETA"));
   }

   public final boolean isFlag() { return flag; }
   public final void setFlag(boolean flag) { ClickGuiScreen.flag = flag; }
   @Nullable
   public final PopupWindow getPopupWindow() { return popupWindow; }
   public final void setPopupWindow(PopupWindow popupWindow) { ClickGuiScreen.popupWindow = popupWindow; }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      value = mouseX;
      value2 = mouseY;
   }

   public final void render(GuiGraphicsExtractor context) {
      if (ClientInterface.INSTANCE.getHellHitPromo()) {
         for (Object object : OnlineUsersService.INSTANCE.getItems3()) {
            PromoModule promo = (PromoModule)object;
            for (Object windowObject : items) ((CategoryWindow)windowObject).applyContains(promo);
         }
      } else {
         for (Object object : items) ((CategoryWindow)object).applyRemoveIf();
      }

      if (!flag3 && !flag2) {
         animation.updateAmount(0.0F);
         flag3 = true;
      }
      animation.applyDoubleValue(0.1F);
      context.pose().pushMatrix();
      context.pose().translate(this.width / 2.0F, this.height / 2.0F);
      if (flag3) context.pose().scale(1.1F - animation.getAmount());
      if (flag2) {
         animation2.applyDoubleValue(1.0F);
         context.pose().scale(1.0F + animation2.getAmount());
         Render2D.INSTANCE.setAmount(1.0F - animation2.getAmount());
         if (animation2.getAmount() >= 0.999F) {
            flag2 = false;
            super.onClose();
         }
      } else {
         animation2.updateAmount(0.0F);
      }
      context.pose().translate(-this.width / 2.0F, -this.height / 2.0F);
      this.renderModernInterface(context);
      context.pose().popMatrix();
      if (popupWindow != null) popupWindow.render2(context, value, value2);
      Render2D.INSTANCE.setAmount(1.0F);
   }

   private void renderModernInterface(GuiGraphicsExtractor context) {
      float sw = this.width;
      float sh = this.height;
      // Compact centered workspace: never cover the whole game viewport.
      float w = Math.min(820.0F, Math.max(280.0F, sw * 0.86F));
      float h = Math.min(520.0F, Math.max(200.0F, sh * 0.84F));
      float x = (sw - w) / 2.0F;
      float y = (sh - h) / 2.0F;
      float top = 48.0F;
      float side = Math.min(154.0F, Math.max(136.0F, w * 0.19F));
      float listWidth = Math.min(224.0F, Math.max(132.0F, w * 0.29F));
      float mainX = x + side;
      float listX = mainX;
      float detailX = listX + listWidth;
      float detailWidth = w - side - listWidth;

      this.quad(context, x, y, w, h, new Color(12, 8, 28, 38), new Color(176, 112, 255, 235), 11);
      this.quad(context, x, y, w, top, new Color(22, 14, 43, 112), new Color(124, 77, 188, 225), 10);
      this.quad(context, x + side, y + top, 1, h - top, new Color(42, 47, 64, 190), new Color(42, 47, 64, 190), 0);
      this.quad(context, detailX, y + top, 1, h - top, new Color(42, 47, 64, 190), new Color(42, 47, 64, 190), 0);

      Fonts.getFontRenderer9().render(context, "LOVEGIRLS BETA", x + 17, y + 17, new Color(245, 242, 255));
      Fonts.getFontRenderer10().render(context, "Modules", x + side + 17, y + 17, new Color(244, 242, 250));
      float searchW = Math.min(190.0F, Math.max(112.0F, w * 0.25F));
      float searchX = x + w - searchW - 14.0F;
      this.quad(context, searchX, y + 10, searchW, 28, new Color(9, 12, 22, 150),
            searchFocused ? new Color(171, 105, 255, 220) : new Color(54, 59, 77, 220), 6);
      Fonts.getFontRenderer10().render(context, searchText.isEmpty() ? "Search modules" : searchText,
            searchX + 10, y + 19, searchText.isEmpty() ? new Color(126, 132, 151) : new Color(238, 233, 248));

      this.quad(context, x + 1, y + top, side - 1, h - top - 1, new Color(14, 10, 30, 72), new Color(76, 48, 113, 190), 0);
      float catY = y + top + 16;
      for (int i = 0; i < items.size(); i++) {
         CategoryWindow window = (CategoryWindow)items.get(i);
         float rowY = catY + i * 36.0F;
         boolean active = i == selectedCategory;
         if (active) {
            this.quad(context, x + 8, rowY - 4, side - 16, 29,
                  new Color(91, 48, 143, 125), new Color(142, 83, 207, 100), 5);
            this.quad(context, x + 8, rowY + 1, 2, 19, new Color(191, 124, 255), new Color(191, 124, 255), 1);
         }
         String label = this.capitalize(window.getCategory().getId());
         Fonts.getFontRenderer10().render(context, label, x + 19, rowY + 5,
               active ? new Color(246, 235, 255) : new Color(151, 158, 177));
      }

      CategoryWindow window = this.currentWindow();
      if (window == null) return;
      List<ModuleComponent> visible = new ArrayList<>();
      for (ModuleComponent component : window.getItems2()) {
         Module module = component.getModule();
         String haystack = (module.getText3() + " " + module.getId() + " " + module.getCategory().getId()).toLowerCase();
         if (searchText.isEmpty() || haystack.contains(searchText.toLowerCase())) visible.add(component);
      }
      Fonts.getFontRenderer10().render(context, visible.size() + " available",
            listX + 16, y + top + 14, new Color(126, 133, 153));
      float rowTop = y + top + 38;
      float rowHeight = 43.0F;
      float listClipBottom = y + h - 54;
      float maxModuleScroll = Math.max(0.0F, visible.size() * rowHeight - (listClipBottom - rowTop));
      moduleScroll = Math.max(0.0F, Math.min(moduleScroll, maxModuleScroll));
      moduleReveal = Math.min(1.0F, moduleReveal + 0.16F);
      int visibleIndex = 0;
      context.enableScissor((int)(listX + 6), (int)rowTop, (int)(detailX - 6), (int)listClipBottom);
      context.pose().pushMatrix();
      context.pose().translate(-(1.0F - moduleReveal) * (listWidth + 18.0F), 0.0F);
      for (ModuleComponent component : visible) {
         float rowY = rowTop + visibleIndex * rowHeight - moduleScroll;
         component.setAmount(listX + 10);
         component.setAmount2(rowY + 8.0F);
         component.setAmount3(listWidth - 20);
         if (rowY + rowHeight > rowTop && rowY < listClipBottom) {
            boolean enabled = component.getModule().getEnabled();
            this.quad(context, listX + 9, rowY, listWidth - 18, 37,
                  enabled ? new Color(69, 37, 102, 112) : new Color(32, 29, 49, 96),
                  enabled ? new Color(193, 128, 255, 225) : new Color(100, 89, 128, 200), 7);
            if (enabled) this.quad(context, listX + 10, rowY + 8, 2, 21,
                  new Color(186, 112, 255), new Color(186, 112, 255), 1);
            Fonts.getFontRenderer10().render(context, component.getModule().getText3(),
                  listX + 19, rowY + 9, enabled ? new Color(248, 239, 255) : new Color(212, 216, 229));
            String sub = this.capitalize(component.getModule().getCategory().getId());
            Fonts.getFontRenderer5().render(context, sub, listX + 19, rowY + 24, new Color(125, 132, 152));
            float switchX = listX + listWidth - 43;
            this.quad(context, switchX, rowY + 10, 30, 17,
                  enabled ? new Color(139, 75, 205, 255) : new Color(55, 52, 75, 255),
                  enabled ? new Color(213, 164, 255, 255) : new Color(117, 106, 145, 230), 9);
            this.quad(context, switchX + (enabled ? 15 : 2), rowY + 12, 13, 13,
                  new Color(255, 250, 255), new Color(255, 255, 255, 235), 7);
            if (enabled) this.quad(context, switchX + 17, rowY + 14, 9, 9,
                  new Color(255, 255, 255, 90), new Color(255, 255, 255, 0), 5);
         }
         visibleIndex++;
      }
      context.pose().popMatrix();
      context.disableScissor();

      this.quad(context, detailX + 1, y + top + 1, detailWidth - 2, h - top - 2,
            new Color(13, 10, 29, 82), new Color(76, 48, 113, 150), 0);
      if (selectedModule == null || selectedModule.getModule() == null) {
         Fonts.getFontRenderer10().render(context, "Select a module", detailX + 18, y + top + 24,
               new Color(205, 209, 224));
         Fonts.getFontRenderer5().render(context, "Its settings will appear here", detailX + 18, y + top + 43,
               new Color(120, 128, 149));
      } else {
         Module module = selectedModule.getModule();
         Fonts.getFontRenderer9().render(context, module.getText3(), detailX + 18, y + top + 22,
               new Color(246, 241, 255));
         Fonts.getFontRenderer5().render(context, this.capitalize(module.getCategory().getId()),
               detailX + 18, y + top + 39, new Color(145, 151, 172));
         this.quad(context, detailX + 16, y + top + 52, detailWidth - 32, 1,
               new Color(48, 54, 73), new Color(48, 54, 73), 0);
         float settingY = y + top + 65 - settingsScroll;
         context.enableScissor((int)(detailX + 8), (int)(y + top + 60), (int)(x + w - 8), (int)(y + h - 8));
         for (Object object : selectedModule.getItems()) {
            SettingComponent setting = (SettingComponent)object;
            setting.setAmount2(detailX + 16);
            setting.setAmount3(settingY);
            if (settingY + Math.max(18, setting.getAmount6()) > y + top + 60 && settingY < y + h - 8) {
               setting.render(context, value, value2, 1.0F);
            }
            settingY += Math.max(22.0F, setting.getAmount6() + 8.0F);
         }
         context.disableScissor();
      }

      float settingsButtonW = 104.0F;
      float settingsButtonH = 27.0F;
      float settingsButtonX = x + w - settingsButtonW - 16.0F;
      float settingsButtonY = y + h - settingsButtonH - 12.0F;
      this.quad(context, settingsButtonX, settingsButtonY, settingsButtonW, settingsButtonH,
            new Color(91, 48, 143, 190), new Color(190, 132, 255, 235), 7);
      Fonts.getFontRenderer10().render(context, "Settings", settingsButtonX + 29, settingsButtonY + 9,
            new Color(250, 244, 255));
   }

   private void drawBackground(GuiGraphicsExtractor context, float x, float y, float w, float h) {
      // Minecraft's NativeImage decoder accepts PNG, not JPEG. Decode the bundled
      // JPG with ImageIO, copy its pixels into NativeImage, then register a GUI texture.
      if (!backgroundTextureLoaded) {
         backgroundTextureLoaded = true;
         try (InputStream input = ClickGuiScreen.class.getResourceAsStream(
               "/assets/catlean/textures/gui/lovegirls_background.jpg")) {
            if (input == null) throw new IllegalStateException("ClickGUI background resource is missing");
            BufferedImage decoded = ImageIO.read(input);
            if (decoded == null) throw new IllegalStateException("ClickGUI background is not a supported image");
            int imageWidth = decoded.getWidth();
            int imageHeight = decoded.getHeight();
            if (imageWidth <= 0 || imageHeight <= 0 || (long) imageWidth * imageHeight > 16777216L) {
               throw new IllegalStateException("Invalid ClickGUI background dimensions: " + imageWidth + "x" + imageHeight);
            }
            NativeImage nativeImage = new NativeImage(imageWidth, imageHeight, false);
            for (int py = 0; py < imageHeight; py++) {
               for (int px = 0; px < imageWidth; px++) {
                  nativeImage.setPixel(px, py, decoded.getRGB(px, py));
               }
            }
            MinecraftHolder.getMinecraft().getTextureManager().register(
                  backgroundTexture, (AbstractTexture)new DynamicTexture(() -> "lovegirls_clickgui_background", nativeImage));
         } catch (Exception exception) {
            backgroundTextureLoaded = false;
            System.err.println("[LOVEGIRLS] Failed to load ClickGUI background: " + exception);
            return;
         }
      }
      context.blit(backgroundTexture, (int)x, (int)y, (int)(x + w), (int)(y + h),
            0.0F, 1.0F, 0.0F, 1.0F);
   }

   private void quad(GuiGraphicsExtractor context, float x, float y, float w, float h, Color fill, Color outline, float radius) {
      TexturedQuadPass.defaultImpl(context.pose(), x, y, w, h, radius, 0.0F, 0.0F, 1.0F,
            fill, outline, 0.0F, 0.0F, 0.0F, 14336, null);
   }

   private String capitalize(String text) {
      if (text == null || text.isEmpty()) return "";
      return Character.toUpperCase(text.charAt(0)) + text.substring(1).replace('-', ' ');
   }

   @Nullable
   private CategoryWindow currentWindow() {
      if (items.isEmpty()) return null;
      selectedCategory = Math.max(0, Math.min(selectedCategory, items.size() - 1));
      return (CategoryWindow)items.get(selectedCategory);
   }

   public void tick() { super.tick(); }

   private final void applyContains(SubCategory subCategory) {
      for (Object object : items) {
         CategoryWindow window = (CategoryWindow)object;
         if (window.getCategory().getSubCategories().contains(subCategory)) {
            for (Object selectorObject : window.getItems()) {
               Selector selector = (Selector)selectorObject;
               if (Intrinsics.areEqual(selector.getSubCategory(), subCategory)) {
                  window.setModuleComponent(null);
                  SoundManager.INSTANCE.getSound5().applyExecuteIfPossible();
                  if (!Intrinsics.areEqual(window.getSelector().getSubCategory(), subCategory)) window.updateSelector(selector);
               }
            }
         }
      }
   }

   public final void updateModule(Module module) {
      for (Object object : items) {
         CategoryWindow window = (CategoryWindow)object;
         for (Object componentObject : window.getItems2()) {
            ModuleComponent component = (ModuleComponent)componentObject;
            if (Intrinsics.areEqual(component.getModule(), module)) {
               window.setModuleComponent(component);
               selectedModule = component;
               selectedCategory = items.indexOf(window);
            }
         }
      }
   }

   public final void applyExecute(Module module) {
      this.applyContains(module.getCategory());
      ThreadManager.INSTANCE.getExecutorService().execute(new OpenTask(300, module));
   }

   public boolean isPauseScreen() { return false; }

   public boolean mouseClicked(MouseButtonEvent click, boolean unused) {
      double mx = click.x();
      double my = click.y();
      int button = click.button();
      if (popupWindow != null) {
         popupWindow.applyEntrySet((int)mx, (int)my, button);
         return false;
      }
      float w = Math.min(820.0F, Math.max(280.0F, this.width * 0.86F));
      float h = Math.min(520.0F, Math.max(200.0F, this.height * 0.84F));
      float x = (this.width - w) / 2.0F;
      float y = (this.height - h) / 2.0F;
      float top = 48.0F;
      float side = Math.min(154.0F, Math.max(136.0F, w * 0.19F));
      float listWidth = Math.min(224.0F, Math.max(132.0F, w * 0.29F));
      float listX = x + side;
      float detailX = listX + listWidth;
      float searchW = Math.min(190.0F, Math.max(112.0F, w * 0.25F));
      float searchX = x + w - searchW - 14.0F;
      searchFocused = mx >= searchX && mx <= searchX + searchW && my >= y + 10 && my <= y + 38;
      if (searchFocused) return false;
      float settingsButtonX = x + w - 120.0F;
      float settingsButtonY = y + h - 39.0F;
      if (mx >= settingsButtonX && mx <= x + w - 16.0F
            && my >= settingsButtonY && my <= y + h - 12.0F) {
         MinecraftHolder.getMinecraft().gui.setScreen(SettingsScreen.INSTANCE);
         return false;
      }
      if (mx >= x && mx <= x + side && my >= y + top + 8) {
         int index = (int)((my - (y + top + 12)) / 36.0);
         if (index >= 0 && index < items.size()) {
            selectedCategory = index;
            moduleReveal = 0.0F;
            selectedModule = null;
            CategoryWindow next = this.currentWindow();
            if (next != null) next.setModuleComponent(null);
            moduleScroll = 0;
            settingsScroll = 0;
         }
         return false;
      }
      CategoryWindow window = this.currentWindow();
      if (window == null) return false;
      if (mx >= listX && mx < detailX) {
         List<ModuleComponent> visible = new ArrayList<>();
         for (ModuleComponent component : window.getItems2()) {
            String haystack = (component.getModule().getText3() + " " + component.getModule().getId() + " " + component.getModule().getCategory().getId()).toLowerCase();
            if (searchText.isEmpty() || haystack.contains(searchText.toLowerCase())) visible.add(component);
         }
         float rowTop = y + top + 38;
         float listClipBottom = y + h - 54;
         if (my < rowTop || my >= listClipBottom) return false;
         int index = (int)((my - rowTop + moduleScroll) / 43.0F);
         if (index >= 0 && index < visible.size()) {
            ModuleComponent component = visible.get(index);
            float rowY = rowTop + index * 43.0F - moduleScroll;
            component.setAmount(listX + 10);
            component.setAmount2(rowY + 8.0F);
            component.setAmount3(listWidth - 20);
            component.applyIsEmpty(mx, my, button);
            if (button == 1 && !component.getItems().isEmpty()) {
               selectedModule = component;
               window.setModuleComponent(component);
               settingsScroll = 0;
            } else if (button == 0 && component.getItems().isEmpty()) {
               selectedModule = null;
               window.setModuleComponent(null);
            }
         }
         return false;
      }
      if (mx >= detailX) {
         if (selectedModule != null) {
            for (Object object : selectedModule.getItems()) {
               SettingComponent setting = (SettingComponent)object;
               if (setting.testAmount(mx, my, button)) setting.updateAmount(mx, my, button);
            }
         }
         return false;
      }
      return false;
   }

   public boolean mouseReleased(MouseButtonEvent click) {
      CategoryWindow window = this.currentWindow();
      if (window != null && selectedModule != null) window.updateAmount(click.x(), click.y(), click.button());
      return super.mouseReleased(click);
   }

   public boolean keyPressed(KeyEvent input) {
      int key = input.key();
      if (popupWindow != null) {
         popupWindow.updateValue(key);
         return false;
      }
      if (searchFocused) {
         if (key == 256) searchFocused = false;
         else if (key == 259 && !searchText.isEmpty()) searchText = searchText.substring(0, searchText.length() - 1);
         else if (key == 261) searchText = "";
         moduleScroll = 0;
         return false;
      }
      CategoryWindow window = this.currentWindow();
      if (window != null && selectedModule != null) {
         window.updateValue(key);
         return false;
      }
      if (key == 256) {
         this.onClose();
         return false;
      }
      return super.keyPressed(input);
   }

   public boolean charTyped(CharacterEvent input) {
      Character ch = ArraysKt.firstOrNull(input.codepointAsString().toCharArray());
      if (ch == null) return super.charTyped(input);
      if (searchFocused && searchText.length() < 32) {
         searchText += ch;
         moduleReveal = 0.0F;
         moduleScroll = 0;
         return false;
      }
      CategoryWindow window = this.currentWindow();
      if (window != null && selectedModule != null) window.updateSymbol(ch);
      return false;
   }

   public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
      float panelWidth = Math.min(820.0F, Math.max(280.0F, this.width * 0.86F));
      float panelX = (this.width - panelWidth) / 2.0F;
      float panelHeight = Math.min(520.0F, Math.max(200.0F, this.height * 0.84F));
      float panelTop = (this.height - panelHeight) / 2.0F;
      float side = Math.min(154.0F, Math.max(136.0F, panelWidth * 0.19F));
      float listWidth = Math.min(224.0F, Math.max(132.0F, panelWidth * 0.29F));
      float left = panelX + side;
      float listRight = left + listWidth;
      float rowTop = panelTop + 48.0F + 38.0F;
      float listClipBottom = panelTop + panelHeight - 54.0F;
      if (x >= left && x < listRight && y >= rowTop && y < listClipBottom) {
         CategoryWindow window = this.currentWindow();
         int count = 0;
         if (window != null) {
            for (ModuleComponent component : window.getItems2()) {
               String haystack = (component.getModule().getText3() + " " + component.getModule().getId()
                     + " " + component.getModule().getCategory().getId()).toLowerCase();
               if (searchText.isEmpty() || haystack.contains(searchText.toLowerCase())) count++;
            }
         }
         float maxScroll = Math.max(0.0F, count * 43.0F - (listClipBottom - rowTop));
         moduleScroll = Math.max(0.0F, Math.min(maxScroll, moduleScroll - (float)vertical * 28.0F));
      } else if (x >= listRight) settingsScroll = Math.max(0, settingsScroll - (float)vertical * 24.0F);
      return false;
   }

   public void onClose() {
      for (Object object : items) ((CategoryWindow)object).update();
      flag = false;
      flag2 = true;
      flag3 = false;
      searchFocused = false;
   }

   public void extractBackground(GuiGraphicsExtractor context, int x, int y, float delta) {
      // Extract the image in Screen's background phase. Minecraft queues blits from
      // this phase before the screen's foreground extraction, keeping all GUI widgets
      // (custom quads, labels, switches and settings) above the wallpaper.
      float w = Math.min(820.0F, Math.max(280.0F, this.width * 0.86F));
      float h = Math.min(520.0F, Math.max(200.0F, this.height * 0.84F));
      float left = (this.width - w) / 2.0F;
      float top = (this.height - h) / 2.0F;
      this.drawBackground(context, left, top, w, h);
   }
   public static final List getItems() { return items; }

   static {
      Iterable categories = ModuleManager.INSTANCE.getItems();
      var windows = new ArrayList(CollectionsKt.collectionSizeOrDefault(categories, 10));
      int index = 0;
      for (Object object : categories) windows.add(new CategoryWindow((Category)object, index++));
      items = windows;
      animation = new Animation(NotificationManager.Notification.Type.OUT_BACK, 150L);
      animation2 = new Animation(NotificationManager.Notification.Type.IN_QUAD, 100L);
   }

   public static final class OpenTask implements Runnable {
      public final int value;
      public final Module module;
      public OpenTask(int value, Module module) { this.value = value; this.module = module; }
      @Override
      public final void run() {
         try { Thread.sleep(this.value); }
         catch (InterruptedException exception) { Thread.currentThread().interrupt(); return; }
         for (Object object : ClickGuiScreen.getItems()) {
            CategoryWindow window = (CategoryWindow)object;
            for (Object componentObject : window.getItems2()) {
               ModuleComponent component = (ModuleComponent)componentObject;
               if (Intrinsics.areEqual(component.getModule(), this.module)) component.applyCurrentTimeMillis();
            }
         }
      }
   }
}