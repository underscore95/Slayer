package me.unfear.Slayer.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import me.unfear.Slayer.Main;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/**
 * Provides command argument suggestions using current registries and player context.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class SlayerTabCompleter implements TabCompleter {
  private final Main plugin;

  public SlayerTabCompleter(Main plugin) {
    this.plugin = plugin;
  }

  @Override
  public List<String> onTabComplete(
      CommandSender sender, Command command, String alias, String[] args) {
    if (args.length == 0 || !command.testPermissionSilent(sender)) {
      return List.of();
    }
    String name = command.getName().toLowerCase(Locale.ROOT);
    if (name.equals("slayer") && args.length > 1 && args[0].equalsIgnoreCase("party")) {
      name = "slayerparty";
      args = Arrays.copyOfRange(args, 1, args.length);
    }
    List<String> out = new ArrayList<>();
    String action = args[0].toLowerCase(Locale.ROOT);
    int n = args.length;
    boolean player = sender instanceof Player;
    switch (name) {
      case "slayer" -> {
        if (n == 1) {
          if (player && sender.hasPermission("slayer.party")) out.add("party");
          if (sender.hasPermission("slayer.openothers")) players(out);
        } else if (n == 2 && sender.hasPermission("slayer.openothers")) out.add("-s");
      }
      case "starttask", "canceltask", "collectrewards" -> {
        String permission =
            switch (name) {
              case "starttask" -> "slayer.starttask.others";
              case "canceltask" -> "slayer.canceltask.others";
              default -> "slayer.collectreward.others";
            };
        if (n == 1 && sender.hasPermission(permission)) players(out);
      }
      case "givepoints" -> {
        if (n == 2) players(out);
        if (n == 3) out.add("-s");
      }
      case "slayerbuy" -> {
        if (n == 1)
          plugin.getSlayerLoader().getShopItems().forEach(i -> out.add(String.valueOf(i.id())));
        if (n == 2 && sender.hasPermission("slayer.buy.others")) players(out);
      }
      case "slayermaster" -> {
        if (player && (n == 1 || (n == 2 && action.equals("shop")))) masters(out);
        if (player && n == 1) out.add("shop");
      }
      case "slayerassignment" -> {
        if (player && n == 1)
          out.addAll(
              List.of(
                  "menu",
                  "info",
                  "skip",
                  "block",
                  "unblock",
                  "prefer",
                  "unprefer",
                  "extend",
                  "reputation"));
        if (player && n == 2 && List.of("block", "unblock", "prefer", "unprefer").contains(action))
          tasks(out);
      }
      case "slayerxp", "slayerlevel" -> {
        List<String> actions =
            name.equals("slayerxp")
                ? List.of("give", "take", "set", "reset", "info", "thresholds")
                : List.of("set", "info", "thresholds");
        if (n == 1) out.addAll(actions);
        if (n == 2 && actions.contains(action) && !action.equals("thresholds")) players(out);
      }
      case "slayerprogress" -> {
        if (sender.hasPermission("slayer.progression.admin")) {
          if (n == 1) out.addAll(List.of("boost", "resolve"));
          if (n == 2 && action.equals("boost")) players(out);
          if (n == 4 && action.equals("resolve")) out.addAll(List.of("retry", "skip"));
        }
      }
      case "slayernpc" -> {
        if (n == 1) {
          out.addAll(List.of("providers", "bind", "unbind"));
          if (player) out.addAll(List.of("convert", "unbind-target"));
        }
        if (n == 2 && List.of("bind", "unbind").contains(action))
          out.addAll(plugin.getNpcRegistry().providerIds());
        if ((player && n == 2 && action.equals("convert")) || (n == 4 && action.equals("bind")))
          masters(out);
      }
      case "slayerencounter" -> {
        if (sender.hasPermission("slayer.encounter.recovery")) {
          if (n == 1) out.add("rewards");
          if (n == 3 && action.equals("rewards")) out.addAll(List.of("retry", "skip"));
        }
        if (player && sender.hasPermission("slayer.open")) {
          if (n == 1) {
            out.addAll(
                List.of(
                    "menu",
                    "log",
                    "claim",
                    "assign",
                    "assignment",
                    "abandon",
                    "stats",
                    "collection",
                    "diagnose"));
            out.addAll(plugin.getEncounters().bossIds());
            if (sender.hasPermission("slayer.encounter.recovery")) out.add("resetcooldown");
          }
          if (n == 2 && List.of("assign", "diagnose").contains(action))
            out.addAll(plugin.getEncounters().bossIds());
          if (n == 2
              && action.equals("resetcooldown")
              && sender.hasPermission("slayer.encounter.recovery")) players(out);
        }
      }
      case "slayerarsenal" -> {
        if (player && n == 1)
          out.addAll(
              List.of(
                  "menu",
                  "collection",
                  "sets",
                  "bonuses",
                  "components",
                  "upgrades",
                  "info",
                  "craft",
                  "upgrade"));
        if (player && n == 2 && List.of("info", "craft", "upgrade").contains(action))
          out.addAll(plugin.getArsenal().completionIds(action));
        if (sender.hasPermission("slayer.arsenal.recovery")) {
          if (n == 1) out.add("recovery");
          if (n == 3 && action.equals("recovery"))
            out.addAll(List.of("inspect", "commit", "discard"));
        }
      }
      case "slayerparty" -> {
        if (player && sender.hasPermission("slayer.party"))
          out.addAll(plugin.getParties().completion((Player) sender, args));
      }
      case "slayercoop" -> {
        if (player && n == 1) out.addAll(List.of("status", "start", "abandon", "close"));
        if (player && n == 2 && action.equals("start")) tasks(out);
      }
      default -> {}
    }
    String prefix = args[n - 1].toLowerCase(Locale.ROOT);
    return out.stream()
        .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix))
        .distinct()
        .sorted(String.CASE_INSENSITIVE_ORDER)
        .toList();
  }

  private void players(List<String> out) {
    Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
  }

  private void masters(List<String> out) {
    plugin.getMasters().all().forEach(m -> out.add(m.id()));
  }

  private void tasks(List<String> out) {
    plugin.getSlayerLoader().getSlayerTasks().forEach(t -> out.add(String.valueOf(t.getId())));
  }
}
