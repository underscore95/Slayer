package me.unfear.Slayer.commands;

import me.unfear.Slayer.Chat;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.menus.SlayerMenu;
import me.unfear.Slayer.menus.SlayerRewardMenu;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Routes the main Slayer command and menu entry points.
 *
 * @author creatorfromhell
 */
public class SlayerCommand implements CommandExecutor {

  public boolean onCommand(
      @NotNull final CommandSender sender,
      @NotNull final Command cmd,
      @NotNull final String label,
      @NotNull final String[] args) {

    if (args.length > 0 && args[0].equalsIgnoreCase("party")) {
      return Main.inst
          .getParties()
          .onCommand(sender, cmd, label, java.util.Arrays.copyOfRange(args, 1, args.length));
    }
    Player target = null;
    if (sender instanceof Player) target = (Player) sender;

    if (args.length > 0) {
      target = Bukkit.getPlayer(args[0]);
      if (!sender.hasPermission(Chat.format("slayer.openothers"))) {
        sender.sendMessage(
            me.unfear.Slayer.Language.message(
                "COMMANDS.SLAYERCOMMAND_1",
                "&cYou need the permission slayer.openothers to do this!"));
        return true;
      }

      if (target == null) {
        sender.sendMessage(
            me.unfear.Slayer.Language.message("COMMANDS.PLAYER_OFFLINE", "&c%player% is offline!")
                .replace("%player%", args[0]));
        return true;
      }
    }

    if (target == null) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message(
              "COMMANDS.SLAYERCOMMAND_2", "&c/slayer [<player>] [-s]"));
      return true;
    }

    if (!target.getName().equals(sender.getName())
        && args.length > 1
        && args[1].equalsIgnoreCase("-s")) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message(
                  "COMMANDS.OPENED_MENU", "&7Opened the Slayer menu for &e%player%")
              .replace("%player%", target.getName()));
    }

    final PlayerData data = Main.inst.getSlayerLoader().getPlayerData(target.getUniqueId());
    if (data.completedCurrentTask()) {
      SlayerRewardMenu.create(target, data).show(target);
    } else {
      SlayerMenu.create(target, data).show(target);
    }

    return true;
  }
}
