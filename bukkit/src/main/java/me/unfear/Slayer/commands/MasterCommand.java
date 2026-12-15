package me.unfear.Slayer.commands;

import me.unfear.Slayer.Main;
import me.unfear.Slayer.Progression;
import me.unfear.Slayer.master.MasterMenu;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Handles Slayer master selection and shop commands.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class MasterCommand implements CommandExecutor {

  public boolean onCommand(
      final CommandSender sender, final Command command, final String label, final String[] args) {

    if (!(sender instanceof Player p)) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message("MASTERS.PLAYER_ONLY", "&cPlayers only."));
      return true;
    }
    if (args.length == 2 && args[0].equalsIgnoreCase("shop")) {
      final var data = Progression.data(p.getUniqueId());
      if (Main.inst.getUnlocks().allows("slayer:master/" + args[1], p, data))
        me.unfear.Slayer.menus.SlayerShopMenu.create(p, data, 0, args[1]).show(p);
      else
        p.sendMessage(
            me.unfear.Slayer.Language.message("MASTERS.LOCKED", "&cThis master is unavailable."));
      return true;
    }
    if (args.length == 0) {
      MasterMenu.open(p, 0);
    } else {
      Main.inst.getMasters().assign(p, Progression.data(p.getUniqueId()), args[0]);
    }
    return true;
  }
}
