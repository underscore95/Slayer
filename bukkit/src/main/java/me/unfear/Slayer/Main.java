package me.unfear.Slayer;

import java.util.Objects;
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

/**
 * Bootstraps the Bukkit plugin and coordinates service registration, scheduling, and shutdown.
 *
 * @author creatorfromhell
 */
public class Main extends JavaPlugin implements SlayerApi {

  public static Main inst;
  private final NamespacedKey itemKey = new NamespacedKey(this, "slayer-shop-item-id");
  private final NamespacedKey entityKey = new NamespacedKey(this, "slayer-from-spawner");
  private final me.unfear.Slayer.unlock.UnlockService unlocks =
      new me.unfear.Slayer.unlock.UnlockService();
  private final me.unfear.Slayer.master.MasterService masters =
      new me.unfear.Slayer.master.MasterService();
  private final me.unfear.Slayer.npc.NpcRegistry npcs = new me.unfear.Slayer.npc.NpcRegistry();
  private me.unfear.Slayer.encounter.EncounterService encounters;

  /**
   * Returns the encounters.
   *
   * @return encounters
   */
  public me.unfear.Slayer.encounter.EncounterService getEncounters() {
    return encounters;
  }

  private me.unfear.Slayer.arsenal.ArsenalService arsenal;

  /**
   * Returns the arsenal.
   *
   * @return arsenal
   */
  public me.unfear.Slayer.arsenal.ArsenalService getArsenal() {
    return arsenal;
  }

  private me.unfear.Slayer.united.CooperativeService cooperative;

  /**
   * Returns the cooperative.
   *
   * @return cooperative
   */
  public me.unfear.Slayer.united.CooperativeService getCooperative() {
    return cooperative;
  }

  private me.unfear.Slayer.united.PartyService parties;

  /**
   * Returns the parties.
   *
   * @return parties
   */
  public me.unfear.Slayer.united.PartyService getParties() {
    return parties;
  }

  private MobTypeLoader mobTypeLoader;
  private SlayerLoader slayerLoader;
  private Language language;

  /**
   * Returns the unlocks.
   *
   * @return unlocks
   */
  public me.unfear.Slayer.unlock.UnlockService getUnlocks() {
    return unlocks;
  }

  /**
   * Returns the masters.
   *
   * @return masters
   */
  public me.unfear.Slayer.master.MasterService getMasters() {
    return masters;
  }

  /**
   * Returns the npc registry.
   *
   * @return npc registry
   */
  public me.unfear.Slayer.npc.NpcRegistry getNpcRegistry() {
    return npcs;
  }

  public void onEnable() {

    inst = this;

    this.saveDefaultConfig();

    language = new Language();

    this.mobTypeLoader = new MobTypeLoader();
    this.slayerLoader = new SlayerLoader();

    if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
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
    if (pm.isPluginEnabled("Citizens")) {
      npcs.register(this, new me.unfear.Slayer.npc.CitizensNpcProvider());
    }
    pm.registerEvents(npcs, this);
    Objects.requireNonNull(getCommand("slayermaster"))
        .setExecutor(new me.unfear.Slayer.commands.MasterCommand());
    pm.registerEvents(new EntityDeathListener(language, slayerLoader), this);
    pm.registerEvents(new SpawnerSpawnListener(), this);
    pm.registerEvents(
        new org.bukkit.event.Listener() {
          @org.bukkit.event.EventHandler
          public void onJoin(final org.bukkit.event.player.PlayerJoinEvent event) {

            if (getConfig().getBoolean("progression.auto-milestones", true)) {
              ProgressionExtras.milestones(
                  event.getPlayer(), slayerLoader.getPlayerData(event.getPlayer().getUniqueId()));
            }
          }
        },
        this);

    parties = new me.unfear.Slayer.united.PartyService(this);
    cooperative = new me.unfear.Slayer.united.CooperativeService(this);
    Objects.requireNonNull(getCommand("slayercoop")).setExecutor(cooperative);
    getServer().getPluginManager().registerEvents(parties, this);
    getServer().getPluginManager().registerEvents(new me.unfear.Slayer.united.PartyMenu(), this);
    Objects.requireNonNull(getCommand("slayerparty")).setExecutor(parties);
    Objects.requireNonNull(getCommand("slayer")).setExecutor(new SlayerCommand());
    Objects.requireNonNull(getCommand("canceltask")).setExecutor(new CancelTaskCommand());
    Objects.requireNonNull(getCommand("collectrewards")).setExecutor(new CollectRewardCommand());
    final ProgressionCommand progressionCommand = new ProgressionCommand();
    for (final String name : new String[] {"slayerxp", "slayerlevel"}) {
      Objects.requireNonNull(getCommand(name)).setExecutor(progressionCommand);
    }
    Objects.requireNonNull(getCommand("slayerprogress")).setExecutor(new ExtrasCommand());
    Objects.requireNonNull(getCommand("starttask")).setExecutor(new StartTaskCommand());
    Objects.requireNonNull(getCommand("slayerbuy"))
        .setExecutor(new SlayerBuyCommand(language, slayerLoader));
    Objects.requireNonNull(getCommand("givepoints"))
        .setExecutor(new GivePointsCommand(language, slayerLoader));
    Objects.requireNonNull(getCommand("reloadslayer"))
        .setExecutor(new ReloadSlayerCommand(mobTypeLoader, language, slayerLoader));
    Objects.requireNonNull(getCommand("slayernpc"))
        .setExecutor(new me.unfear.Slayer.npc.NpcCommand());
    Objects.requireNonNull(getCommand("slayerassignment"))
        .setExecutor(new me.unfear.Slayer.assignment.AssignmentCommand());
    final var completer = new me.unfear.Slayer.commands.SlayerTabCompleter(this);
    for (String name : getDescription().getCommands().keySet()) {
      Objects.requireNonNull(getCommand(name)).setTabCompleter(completer);
    }
    localizeCommands();

    new BukkitRunnable() {
      public void run() {

        slayerLoader.save();
        ProgressionStore.flushAll();
      }
    }.runTaskTimer(this, slayerLoader.getSaveTimer() * 20L, slayerLoader.getSaveTimer() * 20L);
    Bukkit.getServicesManager()
        .register(SlayerApi.class, this, this, org.bukkit.plugin.ServicePriority.Normal);
  }

  public void localizeCommands() {

    for (final String name : getDescription().getCommands().keySet()) {
      final org.bukkit.command.PluginCommand command = getCommand(name);
      if (command != null) {
        command.setPermissionMessage(
            me.unfear.Slayer.Language.message(
                "COMMANDS.COMMAND_DENIED", "&cYou do not have permission to use this command."));
      }
    }
  }

  public void onDisable() {
    Bukkit.getServicesManager().unregisterAll(this);

    if (arsenal != null) arsenal.close();
    if (encounters != null) encounters.close();
    ProgressionStore.close();

    if (slayerLoader != null) {
      // its null if something fails to load and the plugin is disabled
      slayerLoader.save();
    }
  }

  /**
   * Returns the mob type loader.
   *
   * @return mob type loader
   */
  public MobTypeLoader getMobTypeLoader() {

    return mobTypeLoader;
  }

  /**
   * Returns the slayer loader.
   *
   * @return slayer loader
   */
  public SlayerLoader getSlayerLoader() {

    return slayerLoader;
  }

  /**
   * Returns the language.
   *
   * @return language
   */
  public Language getLanguage() {

    return language;
  }

  public NamespacedKey itemKey() {

    return itemKey;
  }

  public NamespacedKey entityKey() {

    return entityKey;
  }

  @Override
  public void registerArena(
      org.bukkit.plugin.Plugin owner,
      String id,
      me.unfear.Slayer.encounter.ArenaProvider provider) {
    encounters.registerArena(owner, id, provider);
  }

  @Override
  public void registerEncounterProvider(
      org.bukkit.plugin.Plugin owner,
      String id,
      me.unfear.Slayer.encounter.EncounterProvider provider) {
    encounters.registerProvider(owner, id, provider);
  }

  @Override
  public void registerEncounterAbility(
      org.bukkit.plugin.Plugin owner,
      String id,
      me.unfear.Slayer.encounter.EncounterAbility ability) {
    encounters.registerAbility(owner, id, ability);
  }

  @Override
  public void registerItemProvider(
      org.bukkit.plugin.Plugin owner,
      String id,
      me.unfear.Slayer.arsenal.ArsenalItemProvider provider) {
    arsenal.registerItemProvider(owner, id, provider);
  }

  @Override
  public void registerModifier(
      org.bukkit.plugin.Plugin owner,
      String id,
      me.unfear.Slayer.arsenal.ArsenalModifier modifier) {
    arsenal.registerModifier(owner, id, modifier);
  }

  @Override
  public void registerNpcProvider(
      org.bukkit.plugin.Plugin owner, me.unfear.Slayer.npc.NpcProvider provider) {
    npcs.register(owner, provider);
  }

  @Override
  public me.unfear.Slayer.united.PartyRegistry.Party party(java.util.UUID player) {
    return parties.party(player);
  }
}
