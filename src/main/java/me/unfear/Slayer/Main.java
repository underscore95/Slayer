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
  private final me.unfear.Slayer.unlock.UnlockService unlocks = new me.unfear.Slayer.unlock.UnlockService();
  private final me.unfear.Slayer.master.MasterService masters = new me.unfear.Slayer.master.MasterService();
  private final me.unfear.Slayer.npc.NpcRegistry npcs = new me.unfear.Slayer.npc.NpcRegistry();
  private me.unfear.Slayer.encounter.EncounterService encounters;
  private me.unfear.Slayer.arsenal.ArsenalService arsenal;
  private me.unfear.Slayer.united.PartyService parties;
  private MobTypeLoader mobTypeLoader;
  private SlayerLoader slayerLoader;
  private Language language;

  public me.unfear.Slayer.encounter.EncounterService getEncounters() { return encounters; }

  public me.unfear.Slayer.arsenal.ArsenalService getArsenal() { return arsenal; }

  public me.unfear.Slayer.united.PartyService getParties() { return parties; }

  public me.unfear.Slayer.unlock.UnlockService getUnlocks() { return unlocks; }

  public me.unfear.Slayer.master.MasterService getMasters() { return masters; }

  public me.unfear.Slayer.npc.NpcRegistry getNpcRegistry() { return npcs; }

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
    masters.reload();
    encounters = new me.unfear.Slayer.encounter.EncounterService(this);
    encounters.reload();
    pm.registerEvents(encounters, this);
    arsenal = new me.unfear.Slayer.arsenal.ArsenalService(this);
    arsenal.reload();
    Bukkit.getScheduler().runTaskTimer(this, arsenal::backgroundSave, 1200L, 1200L);
    pm.registerEvents(arsenal, this);
    Objects.requireNonNull(getCommand("slayerarsenal")).setExecutor(arsenal);
    Objects.requireNonNull(getCommand("slayerencounter")).setExecutor(encounters);
    Bukkit.getScheduler().runTaskTimer(this, encounters::tick, 20L, 20L);
    npcs.register(this, new me.unfear.Slayer.npc.EntityNpcProvider());
    if(pm.isPluginEnabled("Citizens")) {
      npcs.register(this, new me.unfear.Slayer.npc.CitizensNpcProvider());
    }
    pm.registerEvents(npcs, this);
    Objects.requireNonNull(getCommand("slayermaster")).setExecutor(new me.unfear.Slayer.commands.MasterCommand());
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

    parties = new me.unfear.Slayer.united.PartyService(this);
    getServer().getPluginManager().registerEvents(parties, this);
    getServer().getPluginManager().registerEvents(new me.unfear.Slayer.united.PartyMenu(), this);
    Objects.requireNonNull(getCommand("slayerparty")).setExecutor(parties);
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
    Objects.requireNonNull(getCommand("slayernpc")).setExecutor(new me.unfear.Slayer.npc.NpcCommand());
    Objects.requireNonNull(getCommand("slayerassignment")).setExecutor(new me.unfear.Slayer.assignment.AssignmentCommand());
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

    if(arsenal != null) arsenal.close();
    if(encounters != null) encounters.close();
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
