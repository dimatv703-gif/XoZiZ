package su.catlean.client.features.modules.misc;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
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

      if (!this.isBedWars()) {
         this.friendTeams.clear();
         return;
      }

      for (PlayerInfo info : MinecraftHolder.getClientPacketListener().getListedOnlinePlayers()) {
         String name = info.getProfile().name();
         if (!FriendManager.INSTANCE.checkContains(name)) {
            continue;
         }

         int tabColor = this.getTabColor(info);
         Integer previousColor = this.friendTeams.put(name, tabColor);
         if (tabColor != 0 && previousColor != null && previousColor == tabColor) {
            continue;
         }
         if (tabColor != 0 && previousColor != null && previousColor != tabColor) {
            this.notifyTeam(name, tabColor);
         } else if (tabColor != 0 && previousColor == null) {
            this.notifyTeam(name, tabColor);
         }
      }

      this.friendTeams.keySet().removeIf(name -> MinecraftHolder.getClientPacketListener().getListedOnlinePlayers().stream()
         .noneMatch(info -> info.getProfile().name().equals(name)));
   }

   private int getTabColor(PlayerInfo info) {
      String name = info.getProfile().name();
      Component tabName = info.getTabListDisplayName();

      // The server may not send a custom TAB display name. In that case,
      // Minecraft formats the profile name using the player's scoreboard team.
      if (tabName == null) {
         PlayerTeam team = MinecraftHolder.getMinecraft().level.getScoreboard().getPlayersTeam(name);
         if (team != null) {
            tabName = PlayerTeam.formatNameForTeam(team, Component.literal(name));
         }
      }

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

   private boolean isBedWars() {
      Objective sidebar = MinecraftHolder.getMinecraft().level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
      if (sidebar == null) {
         return false;
      }

      String title = (sidebar.getDisplayName().getString() + " " + sidebar.getName()).toLowerCase(Locale.ROOT);
      return title.contains("bedwars") || title.contains("bed wars") || title.contains("bed_wars");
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
         default -> String.format("#%06X", rgb);
      };
      ChatUtil.defaultImpl(this, "Тиммейт " + name + " вступил в " + teamName + " команду", false, 2, null);
   }

   @Override
   public void update4() {
      this.friendTeams.clear();
   }
}
