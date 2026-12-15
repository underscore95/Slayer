package me.unfear.Slayer.commands;

import javax.annotation.Nullable;
import me.unfear.Slayer.Main;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Resolves player arguments supplied to commands.
 *
 * @author creatorfromhell
 */
public class PlayerArg {

  public static @Nullable Player get(
      final CommandSender sender, final String[] args, final int index, final String perm) {

    Player player = null;
    if (sender instanceof Player) {
      player = (Player) sender;
    }

    if (args.length > index && sender.hasPermission(perm)) {
      player = Bukkit.getPlayer(args[index]);
      if (player == null) {
        sender.sendMessage(Main.inst.getLanguage().playerOffline(args[index]));
        return null;
      }
    }
    return player;
  }
}
