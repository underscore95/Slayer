package me.unfear.Slayer.commands;

import me.unfear.Slayer.Language;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.SlayerLoader;
import me.unfear.Slayer.mobtypes.MobTypeLoader;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/**
 * Reloads Slayer configuration and registered gameplay definitions.
 *
 * @author creatorfromhell
 */
public class ReloadSlayerCommand implements CommandExecutor {

  private final MobTypeLoader mobTypeLoader;
  private final Language language;
  private final SlayerLoader config;

  public ReloadSlayerCommand(
      final MobTypeLoader mobTypeLoader, final Language language, final SlayerLoader config) {

    this.mobTypeLoader = mobTypeLoader;
    this.language = language;
    this.config = config;
  }

  @Override
  public boolean onCommand(
      @NotNull final CommandSender sender,
      @NotNull final Command command,
      @NotNull final String label,
      @NotNull final String[] args) {

    language.reloadConfig();
    mobTypeLoader.reloadConfig();
    config.reloadConfig();
    Main.inst.getMasters().reload();
    Main.inst.getEncounters().reload();
    Main.inst.getArsenal().reload();
    Main.inst.getParties().reload();
    Main.inst.localizeCommands();
    sender.sendMessage(
        me.unfear.Slayer.Language.message("COMMANDS.RELOADED", "&aReloaded Slayer config!"));
    return true;
  }
}
