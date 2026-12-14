package me.unfear.Slayer.npc;

import me.unfear.Slayer.Main;
import me.unfear.Slayer.Progression;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public final class NpcCommand implements CommandExecutor {

  public boolean onCommand(final CommandSender sender, final Command command, final String label, final String[] args) {

    if(!sender.hasPermission("slayer.npc.admin")) return true;
    final NpcRegistry registry = Main.inst.getNpcRegistry();
    if(args.length == 1 && args[0].equalsIgnoreCase("providers")) {
      sender.sendMessage(String.join(", ", registry.providerIds()));
      return true;
    }
    boolean ok;
    if(args.length == 4 && args[0].equalsIgnoreCase("bind")) {
      ok = registry.bind(args[1], args[2], args[3]);
    } else if(args.length == 3 && args[0].equalsIgnoreCase("unbind")) {
      ok = registry.unbind(args[1], args[2]);
    } else {
      sender.sendMessage(Progression.message("npc-usage", "&7/slayernpc <providers|bind|unbind> [provider] [npc] [master]"));
      return true;
    }
    sender.sendMessage(ok? Progression.message("npc-success", "&aBinding updated.") : Progression.message("npc-failed", "&cInvalid binding."));
    return true;
  }
}
