package me.unfear.Slayer.commands;

import me.unfear.Slayer.Language;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.SlayerLoader;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Handles administrative Slayer point grants.
 *
 * @author creatorfromhell
 */
public class GivePointsCommand implements CommandExecutor {

  private final Language language;
  private final SlayerLoader slayerLoader;

  public GivePointsCommand(final Language language, final SlayerLoader slayerLoader) {

    this.language = language;
    this.slayerLoader = slayerLoader;
  }

  @Override
  public boolean onCommand(
      @NotNull final CommandSender sender,
      @NotNull final Command command,
      @NotNull final String label,
      @NotNull final String[] args) {

    if (args.length < 2) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message(
              "COMMANDS.GIVEPOINTSCOMMAND_1",
              "&cInvalid usage! /givepoints <amount> <player> [-s]"));
      return true;
    }

    final int amount;
    try {
      amount = Integer.parseInt(args[0]);
    } catch (final NumberFormatException e) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message(
              "COMMANDS.GIVEPOINTSCOMMAND_2", "&cThat isn't an integer!"));
      return true;
    }

    final Player target = Bukkit.getPlayer(args[1]);
    if (target == null) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message(
              "COMMANDS.GIVEPOINTSCOMMAND_3", "&cThat player is offline!"));
      return true;
    }

    final PlayerData data = Main.inst.getSlayerLoader().getPlayerData(target.getUniqueId());
    data.setPoints(data.getPoints() + amount);

    if (!(args.length >= 3 && args[2].equalsIgnoreCase("-s"))) {
      sender.sendMessage(
          me.unfear.Slayer.Language.message(
                  "COMMANDS.POINTS_UPDATED", "&c%player% &7now has &2%points% Slayer Points&7.")
              .replace("%player%", target.getName())
              .replace("%points%", "" + data.getPoints()));
    }

    return true;
  }
}
