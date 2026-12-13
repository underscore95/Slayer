package me.unfear.Slayer;

import me.unfear.Slayer.commands.CancelTaskCommand;
import me.unfear.Slayer.commands.CollectRewardCommand;
import me.unfear.Slayer.commands.ExtrasCommand;
import me.unfear.Slayer.commands.GivePointsCommand;
import me.unfear.Slayer.commands.ProgressionCommand;
import me.unfear.Slayer.commands.ReloadSlayerCommand;
import me.unfear.Slayer.commands.SlayerBuyCommand;
import me.unfear.Slayer.commands.SlayerCommand;
import me.unfear.Slayer.commands.StartTaskCommand;
import me.unfear.Slayer.listeners.EntityDeathListener;
import me.unfear.Slayer.listeners.SpawnerSpawnListener;
import me.unfear.Slayer.mobtypes.MobTypeLoader;
import me.unfear.Slayer.placeholderapi.PlaceholderHook;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Objects;

public class Main extends JavaPlugin {

  public static Main inst;
  private final NamespacedKey itemKey = new NamespacedKey(this, "slayer-shop-item-id");
  private final NamespacedKey entityKey = new NamespacedKey(this, "slayer-from-spawner");
  private MobTypeLoader mobTypeLoader;
  private SlayerLoader slayerLoader;
  private Language language;

  public void onEnable() {

    inst = this;

    this.saveDefaultConfig();

    language = new Language();

    this.mobTypeLoader = new MobTypeLoader();
    this.slayerLoader = new SlayerLoader();

    if(Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
      new PlaceholderHook().hook(getDescription(), getLogger());
    }

    final PluginManager pm = this.getServer().getPluginManager();
    pm.registerEvents(new EntityDeathListener(language, slayerLoader), this);
    pm.registerEvents(new SpawnerSpawnListener(), this);
    pm.registerEvents(new org.bukkit.event.Listener() {
      @org.bukkit.event.EventHandler
      public void onJoin(final org.bukkit.event.player.PlayerJoinEvent event) {

        if(getConfig().getBoolean("progression.auto-milestones", true)) {
          ProgressionExtras.milestones(event.getPlayer(), slayerLoader.getPlayerData(event.getPlayer().getUniqueId()));
        }
      }
    }, this);

    Objects.requireNonNull(getCommand("slayer")).setExecutor(new SlayerCommand());
    Objects.requireNonNull(getCommand("canceltask")).setExecutor(new CancelTaskCommand());
    Objects.requireNonNull(getCommand("collectrewards")).setExecutor(new CollectRewardCommand());
    final ProgressionCommand progressionCommand = new ProgressionCommand();
    for(final String name : new String[]{ "slayerxp", "slayerlevel" }) {
      Objects.requireNonNull(getCommand(name)).setExecutor(progressionCommand);
      Objects.requireNonNull(getCommand(name)).setTabCompleter(progressionCommand);
    }
    Objects.requireNonNull(getCommand("slayerprogress")).setExecutor(new ExtrasCommand());
    Objects.requireNonNull(getCommand("starttask")).setExecutor(new StartTaskCommand());
    Objects.requireNonNull(getCommand("slayerbuy")).setExecutor(new SlayerBuyCommand(language, slayerLoader));
    Objects.requireNonNull(getCommand("givepoints")).setExecutor(new GivePointsCommand(language, slayerLoader));
    Objects.requireNonNull(getCommand("reloadslayer")).setExecutor(new ReloadSlayerCommand(mobTypeLoader, language, slayerLoader));
    localizeCommands();

    new BukkitRunnable() {
      public void run() {

        slayerLoader.save();
        ProgressionStore.flushAll();
      }
    }.runTaskTimer(this, slayerLoader.getSaveTimer() * 20L, slayerLoader.getSaveTimer() * 20L);

  }

  public void localizeCommands() {

    for(final String name : getDescription().getCommands().keySet()) {
      final org.bukkit.command.PluginCommand command = getCommand(name);
      if(command != null) {
        command.setPermissionMessage(Progression.message("command-denied", "&cYou do not have permission to use this command."));
      }
    }
  }

  public void onDisable() {

    ProgressionStore.close();

    if(slayerLoader != null) {
      // its null if something fails to load and the plugin is disabled
      slayerLoader.save();
    }
  }

  public MobTypeLoader getMobTypeLoader() {

    return mobTypeLoader;
  }

  public SlayerLoader getSlayerLoader() {

    return slayerLoader;
  }

  public Language getLanguage() {

    return language;
  }

  public NamespacedKey itemKey() {

    return itemKey;
  }

  public NamespacedKey entityKey() {

    return entityKey;
  }
}
