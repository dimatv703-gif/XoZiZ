package su.catlean.client.features.modules.misc;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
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

      for (Player player : MinecraftHolder.getMinecraft().level.players()) {
         String name = player.getGameProfile().name();
         if (!FriendManager.INSTANCE.checkContains(name)) {
            continue;
         }

         PlayerTeam team = player.getTeam();
         ChatFormatting color = team == null ? ChatFormatting.WHITE : team.getColor();
         int teamColor = color == null || color == ChatFormatting.WHITE || color == ChatFormatting.RESET
            ? 0
            : color.getId();

         Integer previousColor = this.friendTeams.put(name, teamColor);
         if (teamColor != 0 && previousColor != null && previousColor == teamColor) {
            continue;
         }
         if (teamColor != 0 && previousColor == null) {
            this.notifyTeam(name, color);
         } else if (teamColor != 0 && previousColor != teamColor) {
            this.notifyTeam(name, color);
         }
      }

      this.friendTeams.keySet().removeIf(name -> MinecraftHolder.getMinecraft().level.players().stream()
         .noneMatch(player -> player.getGameProfile().name().equals(name)));
   }

   private boolean isBedWars() {
      Objective sidebar = MinecraftHolder.getMinecraft().level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
      if (sidebar == null) {
         return false;
      }

      String title = (sidebar.getDisplayName().getString() + " " + sidebar.getName()).toLowerCase(Locale.ROOT);
      return title.contains("bedwars") || title.contains("bed wars") || title.contains("bed_wars");
   }

   private void notifyTeam(String name, ChatFormatting color) {
      String teamName = switch (color) {
         case DARK_RED, RED -> "красную";
         case GOLD, YELLOW -> "жёлтую";
         case DARK_GREEN, GREEN -> "зелёную";
         case AQUA, DARK_AQUA -> "голубую";
         case DARK_BLUE, BLUE -> "синюю";
         case LIGHT_PURPLE, DARK_PURPLE -> "фиолетовую";
         case DARK_GRAY, GRAY -> "серую";
         case BLACK -> "чёрную";
         default -> color.getName();
      };
      ChatUtil.defaultImpl(this, "Тиммейт " + name + " вступил в " + teamName + " команду", false, 2, null);
   }

   @Override
   public void update4() {
      this.friendTeams.clear();
   }
}
