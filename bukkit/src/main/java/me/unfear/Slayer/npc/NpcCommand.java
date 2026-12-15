package me.unfear.Slayer.npc;

import me.unfear.Slayer.Main;
import org.bukkit.command.*;

/**
 * Handles administrative NPC provider and master binding commands.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class NpcCommand implements CommandExecutor {
  public boolean onCommand(
      final CommandSender sender, final Command command, final String label, final String[] args) {
    if (!sender.hasPermission("slayer.npc.admin")) return true;
    final NpcRegistry registry = Main.inst.getNpcRegistry();
    if (args.length == 1 && args[0].equalsIgnoreCase("providers")) {
      sender.sendMessage(String.join(", ", registry.providerIds()));
      return true;
    }
    boolean ok;
    if ((args.length == 2 && args[0].equalsIgnoreCase("convert"))
        || (args.length == 1 && args[0].equalsIgnoreCase("unbind-target"))) {
      if (!(sender instanceof org.bukkit.entity.Player player)) {
        sender.sendMessage(
            me.unfear.Slayer.Language.message(
                "NPCS.PLAYER_ONLY", "&cThis command requires a player."));
        return true;
      }
      var eye = player.getEyeLocation();
      var hit =
          player
              .getWorld()
              .rayTrace(
                  eye,
                  eye.getDirection(),
                  6.0,
                  org.bukkit.FluidCollisionMode.NEVER,
                  true,
                  0.15,
                  entity -> !entity.equals(player));
      if (hit == null
          || !(hit.getHitEntity() instanceof org.bukkit.entity.LivingEntity entity)
          || entity instanceof org.bukkit.entity.Player) {
        sender.sendMessage(
            me.unfear.Slayer.Language.message(
                "NPCS.NO_TARGET", "&cLook at a non-player living entity within six blocks."));
        return true;
      }
      String uuid = entity.getUniqueId().toString();
      ok =
          args[0].equalsIgnoreCase("convert")
              ? registry.bind("entity", uuid, args[1])
              : registry.unbind("entity", uuid);
      if (ok && args[0].equalsIgnoreCase("convert")) {
        entity.setPersistent(true);
        entity.setRemoveWhenFarAway(false);
      }
      sender.sendMessage(
          ok
              ? me.unfear.Slayer.Language.message("NPCS.SUCCESS", "&aBinding updated.")
              : me.unfear.Slayer.Language.message("NPCS.FAILED", "&cInvalid binding."));
      return true;
    }
    if (args.length == 4 && args[0].equalsIgnoreCase("bind"))
      ok = registry.bind(args[1], args[2], args[3]);
    else if (args.length == 3 && args[0].equalsIgnoreCase("unbind"))
      ok = registry.unbind(args[1], args[2]);
    else {
      sender.sendMessage(
          me.unfear.Slayer.Language.message(
              "NPCS.USAGE",
              "&7/slayernpc <providers|bind|unbind|convert|unbind-target> [arguments]"));
      return true;
    }
    sender.sendMessage(
        ok
            ? me.unfear.Slayer.Language.message("NPCS.SUCCESS", "&aBinding updated.")
            : me.unfear.Slayer.Language.message("NPCS.FAILED", "&cInvalid binding."));
    return true;
  }
}
