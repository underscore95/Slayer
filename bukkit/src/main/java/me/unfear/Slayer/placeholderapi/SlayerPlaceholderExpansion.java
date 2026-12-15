package me.unfear.Slayer.placeholderapi;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.SlayerTask;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.PluginDescriptionFile;
import org.jetbrains.annotations.NotNull;

/**
 * Resolves Slayer data placeholders for PlaceholderAPI.
 *
 * @author creatorfromhell
 */
public class SlayerPlaceholderExpansion extends PlaceholderExpansion {

  private final PluginDescriptionFile pluginDescriptionFile;

  public SlayerPlaceholderExpansion(final PluginDescriptionFile pluginDescriptionFile) {

    this.pluginDescriptionFile = pluginDescriptionFile;
  }

  @Override
  public @NotNull String getIdentifier() {

    return "slayer";
  }

  @Override
  public @NotNull String getAuthor() {

    return pluginDescriptionFile.getAuthors().toString();
  }

  @Override
  public @NotNull String getVersion() {

    return pluginDescriptionFile.getVersion();
  }

  @Override
  public String onRequest(final OfflinePlayer player, String params) {

    if (player == null) return null;

    params = params.toLowerCase();

    if (params.startsWith("arsenal_")) {
      return Main.inst.getArsenal() == null
          ? null
          : Main.inst.getArsenal().placeholder(player, params);
    }

    if (params.startsWith("encounter_") || params.startsWith("boss_assignment_")) {
      return Main.inst.getEncounters() == null
          ? null
          : Main.inst.getEncounters().placeholder(player.getUniqueId(), params);
    }

    final PlayerData data = Main.inst.getSlayerLoader().getPlayerData(player.getUniqueId());
    final SlayerTask task = data.getCurrentTask();

    final String progression = me.unfear.Slayer.ProgressionExtras.placeholder(data, params);
    if (progression != null) return progression;
    if (params.startsWith("reputation_")) {
      return String.valueOf(
          data.assignmentProfile.reputation.getOrDefault(params.substring(11), 0));
    }
    switch (params) {
      case "streak":
        return String.valueOf(data.assignmentProfile.streak);
      case "longest_streak":
        return String.valueOf(data.assignmentProfile.longest);
      case "current_master":
        return data.getMasterId() == null ? "" : data.getMasterId();
      case "points":
        return String.valueOf(data.getPoints());
      case "tasks_completed":
        return String.valueOf(data.getTasksCompleted());
      case "kills":
        return String.valueOf(data.getKills());
      case "required_kills":
        return task == null
            ? me.unfear.Slayer.Language.message("GENERAL.PLACEHOLDER_UNAVAILABLE", "N/A")
            : String.valueOf(task.getKills());
      case "current_task_name":
        return task == null
            ? me.unfear.Slayer.Language.message("GENERAL.PLACEHOLDER_UNAVAILABLE", "N/A")
            : task.getName();
      case "current_task_entity":
        return task == null
            ? me.unfear.Slayer.Language.message("GENERAL.PLACEHOLDER_UNAVAILABLE", "N/A")
            : task.getMobType().getName();
      default:
        return null; // Placeholder is unknown by the Expansion
    }
  }
}
