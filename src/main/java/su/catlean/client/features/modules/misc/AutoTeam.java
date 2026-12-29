package su.catlean.client.features.modules.misc;

import net.minecraft.core.registries.BuiltInRegistries;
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

public final class AutoTeam extends Module {
   @NotNull
   public static final AutoTeam INSTANCE = new AutoTeam();
   private int lastMenuId = -1;
   private int lastTeamColor;

   private AutoTeam() {
      super("auto-team", SubCategories.getSubCategory11(), null, 4, null);
   }

   @Flow
   private void onPlayerUpdate(PlayerUpdateEvent event) {
      if (MinecraftHolder.getMinecraft().player == null || MinecraftHolder.getMinecraft().level == null) {
         this.reset();
         return;
      }

      if (!(MinecraftHolder.getLocalPlayer().containerMenu instanceof ChestMenu menu)
         || MinecraftHolder.getMinecraft().gui.screen() == null
         || MinecraftHolder.getLocalPlayer().getInventory().getItem(0).isEmpty()
         || !this.isWhiteWool(MinecraftHolder.getLocalPlayer().getInventory().getItem(0))) {
         this.reset();
         return;
      }

      int teamColor = TeamCheck.INSTANCE.getDetectedTeamColor();
      if (teamColor == 0) {
         return;
      }

      int woolSlot = this.findWoolSlot(menu, teamColor);
      if (woolSlot < 0 || (this.lastMenuId == menu.containerId && this.lastTeamColor == teamColor)) {
         return;
      }

      this.lastMenuId = menu.containerId;
      this.lastTeamColor = teamColor;
      ContainerUtil.defaultImpl(woolSlot, 0, ContainerInput.PICKUP, false, 8, null);
   }

   private int findWoolSlot(ChestMenu menu, int rgb) {
      String wool = switch (rgb) {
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

   private boolean isWhiteWool(ItemStack stack) {
      return !stack.isEmpty()
         && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("white_wool");
   }

   private void reset() {
      this.lastMenuId = -1;
      this.lastTeamColor = 0;
   }

   @Override
   public void update4() {
      this.reset();
   }
}
