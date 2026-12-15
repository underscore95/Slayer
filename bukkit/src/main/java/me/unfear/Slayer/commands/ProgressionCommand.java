package me.unfear.Slayer.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.Progression;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

/**
 * Handles administrative experience and level commands.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ProgressionCommand implements TabExecutor {

  public boolean onCommand(
      final CommandSender sender, final Command cmd, final String label, final String[] args) {

    if (!sender.hasPermission("slayer.progression.admin")) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message("PROGRESSION.PROGRESSIONCOMMAND_1", "No permission."));
      return true;
    }
    try {
      if (args.length == 1 && args[0].equalsIgnoreCase("thresholds")) {
        for (int i = 1; i <= Progression.curve().getMaxLevel(); i++) {
          sender.sendMessage(
              me.unfear.Slayer.Language.message("PROGRESSION.THRESHOLD_ROW", "%level%: %xp%")
                  .replace("%level%", Integer.toString(i))
                  .replace("%xp%", Long.toString(Progression.curve().getRequiredExperience(i))));
        }
        return true;
      }
      if (args.length < 2) return usage(sender, cmd);
      OfflinePlayer target = null;
      for (final OfflinePlayer p : Bukkit.getOfflinePlayers()) {
        if (args[1].equalsIgnoreCase(p.getName())) {
          target = p;
          break;
        }
      }
      final Player online = Bukkit.getPlayerExact(args[1]);
      if (online != null) target = online;
      if (target == null) {
        sender.sendMessage(
            me.unfear.Slayer.Language.message(
                "PROGRESSION.PROGRESSIONCOMMAND_2", "Unknown player."));
        return true;
      }
      final PlayerData d = Progression.data(target.getUniqueId());
      final String action = args[0].toLowerCase(Locale.ROOT);
      if (action.equals("info")) {
        sender.sendMessage(
            me.unfear.Slayer.Language.message(
                    "PROGRESSION.ADMIN_INFO", "Level %level% | XP %xp% | Remaining %remaining%")
                .replace("%level%", "" + d.getLevel())
                .replace("%xp%", "" + d.getExperience())
                .replace("%remaining%", "" + d.getRemainingExperience()));
        return true;
      }
      long value = action.equals("reset") ? 0 : Long.parseLong(args[2]);
      if (value < 0) throw new IllegalArgumentException();
      final long xp = d.getExperience();
      if (cmd.getName().equalsIgnoreCase("slayerlevel") && action.equals("set")) {
        value = Progression.curve().getRequiredExperience(Math.toIntExact(value));
      } else if (action.equals("give")) {
        value = xp + Math.min(value, Long.MAX_VALUE - xp);
      } else if (action.equals("take")) {
        value = xp - Math.min(value, xp);
      } else if (!action.equals("set") && !action.equals("reset")) return usage(sender, cmd);
      sender.sendMessage(
          Progression.change(d, value, "ADMIN")
              ? me.unfear.Slayer.Language.message(
                  "PROGRESSION.ADMIN_UPDATED", "Progression updated.")
              : me.unfear.Slayer.Language.message(
                  "PROGRESSION.ADMIN_NO_CHANGE", "No change (or cancelled)."));
      return true;
    } catch (final RuntimeException e) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message(
              "PROGRESSION.PROGRESSIONCOMMAND_3", "Invalid progression arguments."));
      return true;
    }
  }

  private boolean usage(final CommandSender sender, final Command cmd) {

    sender.sendMessage(
        cmd.getName().equalsIgnoreCase("slayerlevel")
            ? me.unfear.Slayer.Language.message(
                "COMMANDS.USAGE_SLAYERLEVEL",
                "&c/slayerlevel <set|info|thresholds> [player] [level]")
            : me.unfear.Slayer.Language.message(
                "COMMANDS.USAGE_SLAYERXP",
                "&c/slayerxp <give|take|set|reset|info|thresholds> [player] [amount]"));
    return true;
  }

  public List<String> onTabComplete(
      final CommandSender sender, final Command cmd, final String alias, final String[] args) {

    if (!sender.hasPermission("slayer.progression.admin")) return Collections.emptyList();
    final List<String> out = new ArrayList<>();
    if (args.length == 1) {
      out.addAll(Arrays.asList("info", "set", "give", "take", "reset", "thresholds"));
    }
    if (args.length == 2) for (final Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
    out.removeIf(
        s ->
            !s.toLowerCase(Locale.ROOT).startsWith(args[args.length - 1].toLowerCase(Locale.ROOT)));
    return out;
  }
}
