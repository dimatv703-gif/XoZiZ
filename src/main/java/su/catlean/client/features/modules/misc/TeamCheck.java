package su.catlean.client.features.modules.misc;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.jetbrains.annotations.NotNull;
import su.catlean.api.event.events.player.PlayerUpdateEvent;
import su.catlean.client.features.modules.Module;
import su.catlean.client.features.modules.SubCategories;
import su.catlean.client.services.FriendManager;
import su.catlean.gofra.Flow;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.chat.ChatUtil;

public final class TeamCheck extends Module {
   @NotNull
   public static final TeamCheck INSTANCE = new TeamCheck();
   private final Map<String, Integer> friendTeams = new HashMap<>();

   private TeamCheck() {
      super("team-check", SubCategories.getSubCategory11(), null, 4, null);
   }

   @Flow
   private void onPlayerUpdate(PlayerUpdateEvent event) {
      if (MinecraftHolder.getMinecraft().player == null || MinecraftHolder.getMinecraft().level == null) {
         this.friendTeams.clear();
         return;
      }

      for (PlayerInfo info : MinecraftHolder.getClientPacketListener().getListedOnlinePlayers()) {
         String name = info.getProfile().name();
         if (!FriendManager.INSTANCE.checkContains(name)) {
            continue;
         }

         // Remember the white/unselected state first; notify only after it changes.
         int teamColor = this.getTabColor(info);
         if (teamColor == 0) {
            Player player = MinecraftHolder.getMinecraft().level.getPlayerByUUID(info.getProfile().id());
            if (player != null) {
               teamColor = this.getHeldWoolColor(player.getMainHandItem());
            }
         }

         Integer previousColor = this.friendTeams.put(name, teamColor);
         if (teamColor != 0 && previousColor != null && previousColor != 0 && previousColor == teamColor) {
            continue;
         }
         if (teamColor != 0 && previousColor != null && previousColor != teamColor) {
            this.notifyTeam(name, teamColor);
         }
      }

      this.friendTeams.keySet().removeIf(name -> MinecraftHolder.getClientPacketListener().getListedOnlinePlayers().stream()
         .noneMatch(info -> info.getProfile().name().equals(name)));
   }

   private int getTabColor(PlayerInfo info) {
      Component tabName = info.getTabListDisplayName();
      if (tabName == null) {
         return 0;
      }

      TextColor color = this.findTextColor(tabName);
      if (color == null || color.getValue() == 0xFFFFFF) {
         return 0;
      }
      return color.getValue();
   }

   private TextColor findTextColor(Component component) {
      TextColor color = component.getStyle().getColor();
      if (color != null) {
         return color;
      }

      for (Component sibling : component.getSiblings()) {
         color = this.findTextColor(sibling);
         if (color != null) {
            return color;
         }
      }
      return null;
   }

   private int getHeldWoolColor(ItemStack stack) {
      if (stack.is(Items.WHITE_WOOL)) return 0;
      if (stack.is(Items.RED_WOOL)) return 0xFF5555;
      if (stack.is(Items.ORANGE_WOOL)) return 0xFFAA00;
      if (stack.is(Items.YELLOW_WOOL)) return 0xFFFF55;
      if (stack.is(Items.LIME_WOOL)) return 0x55FF55;
      if (stack.is(Items.GREEN_WOOL)) return 0x00AA00;
      if (stack.is(Items.LIGHT_BLUE_WOOL)) return 0x55FFFF;
      if (stack.is(Items.CYAN_WOOL)) return 0x00AAAA;
      if (stack.is(Items.BLUE_WOOL)) return 0x5555FF;
      if (stack.is(Items.PURPLE_WOOL)) return 0xAA00AA;
      if (stack.is(Items.MAGENTA_WOOL)) return 0xFF55FF;
      if (stack.is(Items.PINK_WOOL)) return 0xFF55FF;
      if (stack.is(Items.BROWN_WOOL)) return 0xAA5500;
      if (stack.is(Items.BLACK_WOOL)) return 0x000000;
      if (stack.is(Items.GRAY_WOOL)) return 0x555555;
      if (stack.is(Items.LIGHT_GRAY_WOOL)) return 0xAAAAAA;
      return 0;
   }

   private void notifyTeam(String name, int rgb) {
      String teamName = switch (rgb) {
         case 0xFF5555, 0xAA0000 -> "красную";
         case 0xFFFF55, 0xFFAA00 -> "жёлтую";
         case 0x55FF55, 0x00AA00 -> "зелёную";
         case 0x55FFFF, 0x00AAAA -> "голубую";
         case 0x5555FF, 0x0000AA -> "синюю";
         case 0xFF55FF, 0xAA00AA -> "фиолетовую";
         case 0x555555, 0xAAAAAA -> "серую";
         case 0x000000 -> "чёрную";
         case 0xAA5500 -> "коричневую";
         default -> String.format("#%06X", rgb);
      };
      ChatUtil.defaultImpl(this, "Тиммейт " + name + " вступил в " + teamName + " команду", false, 2, null);
   }

   @Override
   public void update4() {
      this.friendTeams.clear();
   }
}
