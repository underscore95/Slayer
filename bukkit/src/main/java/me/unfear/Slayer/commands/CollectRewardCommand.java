package me.unfear.Slayer.commands;

import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Handles remote assignment reward collection.
 *
 * @author creatorfromhell
 */
public class CollectRewardCommand implements CommandExecutor {

  @Override
  public boolean onCommand(
      @NotNull final CommandSender sender,
      @NotNull final Command command,
      @NotNull final String label,
      @NotNull final String[] args) {

    final Player player = PlayerArg.get(sender, args, 0, "slayer.collectreward.others");
    if (player == null) return true;

    final PlayerData data = Main.inst.getSlayerLoader().getPlayerData(player.getUniqueId());
    if (data.completedCurrentTask()) {
      player.sendMessage(Main.inst.getLanguage().rewardClaimed());
      me.unfear.Slayer.assignment.AssignmentService.claim(data);
    } else {
      sender.sendMessage(Main.inst.getLanguage().taskNotComplete());
    }
    return true;
  }
}
