package su.catlean.client.features.modules.misc;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jetbrains.annotations.NotNull;
import su.catlean.api.event.events.player.PlayerUpdateEvent;
import su.catlean.client.features.modules.Module;
import su.catlean.client.features.modules.SubCategories;
import dev.dimatv703.zizaclient.addon.FriendsACModule;
import su.catlean.gofra.Flow;
import su.catlean.utils.MinecraftHolder;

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
         if (!FriendsACModule.INSTANCE.isAutoAcceptFriend(name)) {
            continue;
         }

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

   public int getDetectedTeamColor() {
      if (MinecraftHolder.getMinecraft().player == null || MinecraftHolder.getMinecraft().level == null) {
         return 0;
      }

      for (PlayerInfo info : MinecraftHolder.getClientPacketListener().getListedOnlinePlayers()) {
         if (!FriendsACModule.INSTANCE.isAutoAcceptFriend(info.getProfile().name())) {
            continue;
         }

         int color = this.getTabColor(info);
         if (color == 0) {
            Player player = MinecraftHolder.getMinecraft().level.getPlayerByUUID(info.getProfile().id());
            if (player != null) {
               color = this.getHeldWoolColor(player.getMainHandItem());
            }
         }

         if (color != 0) {
            return color;
         }
      }
      return 0;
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
      String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
      return switch (item) {
         case "white_wool" -> 0;
         case "red_wool" -> 0xFF5555;
         case "orange_wool" -> 0xFFAA00;
         case "yellow_wool" -> 0xFFFF55;
         case "lime_wool" -> 0x55FF55;
         case "green_wool" -> 0x00AA00;
         case "light_blue_wool" -> 0x55FFFF;
         case "cyan_wool" -> 0x00AAAA;
         case "blue_wool" -> 0x5555FF;
         case "purple_wool" -> 0xAA00AA;
         case "magenta_wool", "pink_wool" -> 0xFF55FF;
         case "brown_wool" -> 0xAA5500;
         case "black_wool" -> 0x000000;
         case "gray_wool" -> 0x555555;
         case "light_gray_wool" -> 0xAAAAAA;
         default -> 0;
      };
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

      Component message = Component.literal("Тиммейт " + name + " вступил в ")
         .append(Component.literal(teamName + " команду")
            .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb))));
      MinecraftHolder.getLocalPlayer().sendSystemMessage(message);
   }

   @Override
   public void update4() {
      this.friendTeams.clear();
   }
}
