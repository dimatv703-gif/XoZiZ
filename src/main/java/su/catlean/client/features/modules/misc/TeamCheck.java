package su.catlean.client.features.modules.misc;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.client.multiplayer.PlayerInfo;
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
      Component tabName = info.getTabListDisplayName();
      if (tabName == null) {
         return 0;
      }

      TextColor color = tabName.getStyle().getColor();
      if (color == null) {
         for (Component sibling : tabName.getSiblings()) {
            color = sibling.getStyle().getColor();
            if (color != null) {
               break;
            }
         }
      }

      if (color == null || color.getValue() == 0xFFFFFF) {
         return 0;
      }
      return color.getValue();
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
      ChatFormatting formatting = null;
      for (ChatFormatting candidate : ChatFormatting.values()) {
         Integer candidateColor = candidate.getColor();
         if (candidateColor != null && candidateColor == rgb) {
            formatting = candidate;
            break;
         }
      }

      String teamName = formatting == null ? String.format("#%06X", rgb) : switch (formatting) {
         case DARK_RED, RED -> "красную";
         case GOLD, YELLOW -> "жёлтую";
         case DARK_GREEN, GREEN -> "зелёную";
         case AQUA, DARK_AQUA -> "голубую";
         case DARK_BLUE, BLUE -> "синюю";
         case LIGHT_PURPLE, DARK_PURPLE -> "фиолетовую";
         case DARK_GRAY, GRAY -> "серую";
         case BLACK -> "чёрную";
         default -> formatting.getName();
      };
      ChatUtil.defaultImpl(this, "Тиммейт " + name + " вступил в " + teamName + " команду", false, 2, null);
   }

   @Override
   public void update4() {
      this.friendTeams.clear();
   }
}
