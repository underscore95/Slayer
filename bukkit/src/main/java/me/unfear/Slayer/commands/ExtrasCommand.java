package me.unfear.Slayer.commands;

import me.unfear.Slayer.Progression;
import me.unfear.Slayer.ProgressionExtras;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Handles supplementary progression commands.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ExtrasCommand implements CommandExecutor {

  public boolean onCommand(
      @NotNull final CommandSender sender,
      @NotNull final Command cmd,
      @NotNull final String label,
      @NotNull final String[] args) {

    if (args.length == 0 && sender instanceof final Player p) {
      ProgressionExtras.menu(p, Progression.data(p.getUniqueId()));
      return true;
    }
    if (args.length == 4
        && args[0].equalsIgnoreCase("resolve")
        && sender.hasPermission("slayer.progression.admin")) {
      try {
        if (!args[3].equalsIgnoreCase("skip") && !args[3].equalsIgnoreCase("retry")) {
          return usage(sender);
        }
        final boolean ok =
            me.unfear.Slayer.MilestoneDelivery.resolve(
                java.util.UUID.fromString(args[1]),
                Integer.parseInt(args[2]),
                args[3].equalsIgnoreCase("skip"));
        sender.sendMessage(
            me.unfear.Slayer.Language.message(
                ok ? "delivery-resolved" : "delivery-not-resolved",
                ok ? "&aDelivery resolved." : "&cNo pending delivery resolved."));
        return true;
      } catch (final IllegalArgumentException e) {
        return usage(sender);
      }
    }
    if (args.length == 4
        && args[0].equalsIgnoreCase("boost")
        && sender.hasPermission("slayer.progression.admin")) {
      final Player p = Bukkit.getPlayerExact(args[1]);
      if (p == null) return usage(sender);
      try {
        if (ProgressionExtras.boost(
            p.getUniqueId(), Double.parseDouble(args[2]), Long.parseLong(args[3]))) {
          sender.sendMessage(
              me.unfear.Slayer.Language.message("PROGRESSION.BOOST_SET", "&aBoost applied."));
          return true;
        }
      } catch (final NumberFormatException ignored) {
      }
    }
    return usage(sender);
  }

  private boolean usage(final CommandSender sender) {

    sender.sendMessage(
        me.unfear.Slayer.Language.message(
            "COMMANDS.USAGE_SLAYERPROGRESS",
            "&c/slayerprogress [boost <player> <multiplier> <minutes> | resolve <uuid> <level>"
                + " <retry|skip>]"));
    return true;
  }
}
