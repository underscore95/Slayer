package me.unfear.Slayer.commands;

import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Handles administrative assignment cancellation requests.
 *
 * @author creatorfromhell
 */
public class CancelTaskCommand implements CommandExecutor {

  @Override
  public boolean onCommand(
      @NotNull final CommandSender sender,
      @NotNull final Command command,
      @NotNull final String label,
      @NotNull final String[] args) {

    final Player player = PlayerArg.get(sender, args, 0, "slayer.canceltask.others");
    if (player == null) return true;

    if (!Main.inst.getSlayerLoader().isCancelTask()) {
      player.sendMessage(
          me.unfear.Slayer.Language.message(
              "COMMANDS.CANCEL_DISABLED", "&cCancelling tasks is disabled in the config.yml!"));
      return true;
    }

    final PlayerData playerData = Main.inst.getSlayerLoader().getPlayerData(player.getUniqueId());
    if (playerData.completedCurrentTask()) {
      sender.sendMessage(Main.inst.getLanguage().tryCancelCompletedTask(player.getName()));
      return true;
    } else if (playerData.getCurrentTask() == null) {
      sender.sendMessage(Main.inst.getLanguage().tryCancelNullTask(player.getName()));
      return true;
    }

    if (!me.unfear.Slayer.assignment.AssignmentService.cancel(playerData, false)) return true;
    sender.sendMessage(Main.inst.getLanguage().taskCancelled());
    return true;
  }
}
