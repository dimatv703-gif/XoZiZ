package su.catlean.client.features.modules.misc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import su.catlean.api.event.events.player.PlayerUpdateEvent;
import su.catlean.client.features.modules.Module;
import su.catlean.client.features.modules.SubCategories;
import su.catlean.gofra.Flow;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.inventory.ContainerUtil;
import su.catlean.client.services.InventoryManager;

public final class AutoTeam extends Module {
   @NotNull
   public static final AutoTeam INSTANCE = new AutoTeam();
   private int targetTeamColor;
   private int pendingTeamColor;
   private int selectedTeamColor;
   private int lastMenuId = -1;
   private int retryTicks;

   private AutoTeam() {
      super("auto-team", SubCategories.getSubCategory11(), null, 4, null);
   }

   @Flow
   private void onPlayerUpdate(PlayerUpdateEvent event) {
      if (MinecraftHolder.getMinecraft().player == null || MinecraftHolder.getMinecraft().level == null) {
         this.reset();
         return;
      }

      if (this.retryTicks > 0) {
         this.retryTicks--;
      }

      int detectedColor = TeamCheck.INSTANCE.getDetectedTeamColor();
      if (detectedColor != 0 && detectedColor != this.targetTeamColor) {
         this.targetTeamColor = detectedColor;
         this.pendingTeamColor = 0;
         this.selectedTeamColor = 0;
         this.lastMenuId = -1;
         this.retryTicks = 0;
      }

      if (this.targetTeamColor == 0) {
         return;
      }

      if (this.pendingTeamColor != 0
         && this.isWoolColor(MinecraftHolder.getLocalPlayer().getInventory().getItem(0), this.pendingTeamColor)) {
         this.selectedTeamColor = this.pendingTeamColor;
         this.pendingTeamColor = 0;
         this.lastMenuId = -1;
         this.retryTicks = 0;
         if (MinecraftHolder.getLocalPlayer().containerMenu instanceof ChestMenu) {
            MinecraftHolder.getLocalPlayer().closeContainer();
         }
         return;
      }

      if (this.selectedTeamColor == this.targetTeamColor) {
         return;
      }

      if (MinecraftHolder.getLocalPlayer().containerMenu instanceof ChestMenu menu
         && MinecraftHolder.getMinecraft().gui.screen() != null) {
         if (this.retryTicks > 0) {
            return;
         }

         int woolSlot = this.findWoolSlot(menu, this.targetTeamColor);
         if (woolSlot < 0) {
            this.retryTicks = 5;
            return;
         }

         this.lastMenuId = menu.containerId;
         this.pendingTeamColor = this.targetTeamColor;
         this.retryTicks = 12;
         ContainerUtil.defaultImpl(woolSlot, 0, ContainerInput.PICKUP, false, 8, null);
         return;
      }

      if (this.pendingTeamColor != 0) {
         if (this.isWoolColor(MinecraftHolder.getLocalPlayer().getInventory().getItem(0), this.pendingTeamColor)) {
            this.selectedTeamColor = this.pendingTeamColor;
            this.pendingTeamColor = 0;
            this.lastMenuId = -1;
            this.retryTicks = 0;
            return;
         }

         if (this.retryTicks > 0) {
            return;
         }

         this.pendingTeamColor = 0;
         this.lastMenuId = -1;
      }

      if (this.retryTicks > 0) {
         return;
      }

      ItemStack firstSlot = MinecraftHolder.getLocalPlayer().getInventory().getItem(0);
      if (!this.isAnyWool(firstSlot)) {
         this.retryTicks = 20;
         return;
      }

      // The team selector is opened by right-clicking the wool in inventory slot 0.
      InventoryManager.INSTANCE.applyGetInventory2(0);
      ContainerUtil.defaultImpl(InteractionHand.MAIN_HAND, 0.0F, 0.0F, 6, null);
      this.retryTicks = 20;
   }

   private int findWoolSlot(ChestMenu menu, int rgb) {
      String wool = this.woolPath(rgb);
      if (wool == null) {
         return -1;
      }

      for (int slot = 0; slot < menu.getContainer().getContainerSize(); slot++) {
         ItemStack stack = menu.getSlot(slot).getItem();
         if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(wool)) {
            return slot;
         }
      }
      return -1;
   }

   private boolean isAnyWool(ItemStack stack) {
      return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_wool");
   }

   private boolean isWoolColor(ItemStack stack, int rgb) {
      String expected = this.woolPath(rgb);
      return expected != null && !stack.isEmpty()
         && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(expected);
   }

   private String woolPath(int rgb) {
      return switch (rgb) {
         case 0xFF5555, 0xAA0000 -> "red_wool";
         case 0xFFAA00 -> "orange_wool";
         case 0xFFFF55 -> "yellow_wool";
         case 0x55FF55 -> "lime_wool";
         case 0x00AA00 -> "green_wool";
         case 0x55FFFF -> "light_blue_wool";
         case 0x00AAAA -> "cyan_wool";
         case 0x5555FF, 0x0000AA -> "blue_wool";
         case 0xAA00AA -> "purple_wool";
         case 0xFF55FF -> "magenta_wool";
         case 0xAA5500 -> "brown_wool";
         case 0x000000 -> "black_wool";
         case 0x555555 -> "gray_wool";
         case 0xAAAAAA -> "light_gray_wool";
         default -> null;
      };
   }

   private void reset() {
      this.targetTeamColor = 0;
      this.pendingTeamColor = 0;
      this.selectedTeamColor = 0;
      this.lastMenuId = -1;
      this.retryTicks = 0;
   }

   @Override
   public void update4() {
      this.reset();
   }
}
