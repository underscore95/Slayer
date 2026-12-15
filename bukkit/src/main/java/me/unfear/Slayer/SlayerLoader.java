package me.unfear.Slayer;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;
import me.unfear.Slayer.mobtypes.MobType;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Loads configured Slayer tasks and shop items and manages player records.
 *
 * @author creatorfromhell
 */
public class SlayerLoader {

  private ArrayList<SlayerTask> slayerTasks;
  private HashSet<PlayerData> playerData;
  private boolean allowSpawners;
  private int saveTimer;
  private ArrayList<ShopItem> shopItems;
  private boolean actionBarEnabled;
  private boolean claimRewardOpensMainMenu;
  private String shopBackCommand;
  private String mainBackCommand;
  private String rewardBackCommand;
  private String monstersBackCommand;
  private boolean cancelTask;
  private SlayerExperience experience;

  public SlayerLoader() {

    reloadConfig();
  }

  /**
   * Returns the experience.
   *
   * @return experience
   */
  public SlayerExperience getExperience() {
    return experience;
  }

  public void reloadConfig() {

    this.slayerTasks = new ArrayList<>();

    final FileConfiguration config = Main.inst.getConfig();
    try {
      config.load(new File(Main.inst.getDataFolder(), "config.yml"));
    } catch (final IOException | InvalidConfigurationException e) {
      e.printStackTrace();
    }

    experience = new SlayerExperience(config.getConfigurationSection("progression"));
    allowSpawners = config.getBoolean("allow-spawners");
    saveTimer = config.getInt("save-timer");
    actionBarEnabled = config.getBoolean("action-bar-enabled", false);
    claimRewardOpensMainMenu = config.getBoolean("claim-reward-opens-main-menu", false);

    shopBackCommand = config.getString("back-buttons.shop", "none");
    monstersBackCommand = config.getString("back-buttons.monsters", "none");
    rewardBackCommand = config.getString("back-buttons.reward", "none");
    mainBackCommand = config.getString("back-buttons.main", "none");

    cancelTask = config.getBoolean("cancel-task", true);

    // load the tasks
    final ConfigurationSection tasksConfig = config.getConfigurationSection("tasks");
    if (tasksConfig == null) {
      Main.inst.getLogger().severe("Failed to load slayer tasks.");
      Main.inst.getPluginLoader().disablePlugin(Main.inst);
      return;
    }

    for (final String idString : tasksConfig.getKeys(false)) {

      Integer id = null;
      try {
        id = Integer.parseInt(idString);
      } catch (final NumberFormatException e) {
        Main.inst
            .getLogger()
            .severe("Failed to load a slayer task, id isn't a number (id=" + idString + ")");
        Main.inst.getPluginLoader().disablePlugin(Main.inst);
        return;
      }

      final String mobTypeString = tasksConfig.getString(id + ".mob-type");
      final Integer kills = tasksConfig.getInt(id + ".kills");
      final String name = tasksConfig.getString(id + ".name");
      final ArrayList<String> description =
          (ArrayList<String>) tasksConfig.getStringList(id + ".description");
      final Integer reward = tasksConfig.getInt(id + ".reward");

      if (mobTypeString == null
          || kills == null
          || name == null
          || description == null
          || reward == null) {
        Main.inst.getLogger().severe("Failed to load a slayer task, missing value (id=" + id + ")");
        Main.inst.getPluginLoader().disablePlugin(Main.inst);
        return;
      }

      try {
        Integer.parseInt(mobTypeString);
      } catch (final NumberFormatException e) {
        Main.inst
            .getLogger()
            .severe(
                "Failed to load a slayer task, mob type isn't an integer (id="
                    + id
                    + ", mob type: "
                    + mobTypeString
                    + ")");
        Main.inst
            .getLogger()
            .severe(
                "Just updated to v0.1.0? Take a look at this:"
                    + " https://github.com/unfear-underscore/Slayer/wiki/Updating-to-0.1.0");
        Main.inst.getPluginLoader().disablePlugin(Main.inst);
        return;
      }

      final MobType mobType =
          Main.inst.getMobTypeLoader().getMobType(Integer.parseInt(mobTypeString));

      if (mobType == null) {
        Main.inst
            .getLogger()
            .severe(
                "Failed to load a slayer task, mob type not a mob (id="
                    + id
                    + ", mob type id: "
                    + mobTypeString
                    + ")");
        Main.inst.getPluginLoader().disablePlugin(Main.inst);
        return;
      }

      if (kills < 1) {
        Main.inst
            .getLogger()
            .severe("Failed to load a slayer task, kills required < 1 (id=" + id + ")");
        Main.inst.getPluginLoader().disablePlugin(Main.inst);
        return;
      }

      if (reward < 0) {
        Main.inst.getLogger().severe("Failed to load a slayer task, reward < 0 (id=" + id + ")");
        Main.inst.getPluginLoader().disablePlugin(Main.inst);
        return;
      }

      final SlayerTask task = new SlayerTask(id, mobType, kills, name, description, reward);
      task.configureExperience(
          tasksConfig.getInt(id + ".required-level", 1),
          tasksConfig.getLong(
              id + ".experience-per-kill",
              config.getLong("progression.default-experience-per-kill", 25)),
          tasksConfig.getLong(
              id + ".completion-experience",
              config.getLong("progression.default-completion-experience", 0)));
      slayerTasks.add(task);
    }

    this.shopItems = new ArrayList<>();

    final ConfigurationSection shopSection = config.getConfigurationSection("shop");
    if (shopSection != null) {
      for (String key : shopSection.getKeys(false)) {
        Integer id = null;
        try {
          id = Integer.parseInt(key);
        } catch (final NumberFormatException e) {
          Main.inst
              .getLogger()
              .severe("Failed to load a shop item, id isn't a number (id=" + key + ")");
          Main.inst.getPluginLoader().disablePlugin(Main.inst);
          return;
        }

        key += ".";
        final String name = shopSection.getString(key + "name");
        final ArrayList<String> description =
            (ArrayList<String>) shopSection.getStringList(key + "description");
        final Integer cost = shopSection.getInt(key + "cost");
        final ArrayList<String> commands =
            (ArrayList<String>) shopSection.getStringList(key + "commands");
        final String materialString = shopSection.getString(key + "material");
        final Integer itemAmount = shopSection.getInt(key + "itemAmount");
        final Integer purchases = shopSection.getInt(key + "purchases");

        if (name == null
            || description == null
            || cost == null
            || commands == null
            || materialString == null
            || itemAmount == null
            || purchases == null) {
          Main.inst
              .getLogger()
              .severe("Failed to load a shop item, missing value (id=" + key + ")");
          Main.inst.getPluginLoader().disablePlugin(Main.inst);
          return;
        }

        final Material material = Material.valueOf(materialString);
        if (material == null) {
          Main.inst
              .getLogger()
              .severe("Failed to load a shop item, material is an invalid item (id=" + key + ")");
          Main.inst.getPluginLoader().disablePlugin(Main.inst);
          return;
        }

        if (itemAmount < 1 || itemAmount > 64) {
          Main.inst
              .getLogger()
              .severe(
                  "Failed to load a shop item, item amount must be between 1 and 64 (id="
                      + key
                      + ")");
          Main.inst.getPluginLoader().disablePlugin(Main.inst);
          return;
        }

        if (purchases != -1 && purchases < 1) {
          Main.inst
              .getLogger()
              .severe("Failed to load a shop item, purchases must be >0 or -1 (id=" + key + ")");
          Main.inst.getPluginLoader().disablePlugin(Main.inst);
          return;
        }

        if (cost < 0) {
          Main.inst
              .getLogger()
              .severe("Failed to load a shop item, cost must be >= 0 (id=" + key + ")");
          Main.inst.getPluginLoader().disablePlugin(Main.inst);
          return;
        }

        shopItems.add(
            new ShopItem(id, name, description, cost, commands, material, itemAmount, purchases));
      }
    }

    if (shopSection == null || shopItems.size() == 0) {
      Main.inst
          .getLogger()
          .warning(
              "No shop items found in config.yml, players will be unable to spend slayer points.");
    }

    // DATA
    if (playerData != null) {
      save();
    }
    playerData = new HashSet<>();
  }

  public boolean isClaimRewardOpensMainMenu() {

    return claimRewardOpensMainMenu;
  }

  public String getShopBackCommand(final String player) {

    return shopBackCommand.replace("%player%", player);
  }

  public String getMainBackCommand(final String player) {

    return mainBackCommand.replace("%player%", player);
  }

  public String getRewardBackCommand(final String player) {

    return rewardBackCommand.replace("%player%", player);
  }

  public String getMonstersBackCommand(final String player) {

    return monstersBackCommand.replace("%player%", player);
  }

  /**
   * Returns the slayer tasks.
   *
   * @return slayer tasks
   */
  public ArrayList<SlayerTask> getSlayerTasks() {

    return slayerTasks;
  }

  public boolean isAllowSpawners() {

    return allowSpawners;
  }

  public boolean isActionBarEnabled() {

    return actionBarEnabled;
  }

  public boolean isCancelTask() {

    return cancelTask;
  }

  public PlayerData getPlayerData(final UUID uuid) {
    // is it already in memory?
    for (final PlayerData data : this.playerData) {
      if (data.getPlayer().equals(uuid)) {
        return data;
      }
    }

    // is it on disk?
    final File file = new File(Main.inst.getDataFolder(), "data" + File.separator + uuid + ".yml");
    if (file.exists()) {
      final FileConfiguration dataConfig = YamlConfiguration.loadConfiguration(file);

      final Integer kills = dataConfig.getInt("kills");
      SlayerTask slayerTask = getSlayerTask(dataConfig.getInt("current-task"));
      if (!dataConfig.isSet("current-task")) {
        slayerTask = null;
      } else if (dataConfig.isConfigurationSection("assignment")) {
        final MobType mob =
            Main.inst.getMobTypeLoader().getMobType(dataConfig.getInt("assignment.mob"));
        if (mob == null) {
          throw new IllegalStateException("Missing mob for saved assignment: " + uuid);
        }
        slayerTask =
            new SlayerTask(
                dataConfig.getInt("current-task"),
                mob,
                dataConfig.getInt("assignment.kills"),
                dataConfig.getString("assignment.name"),
                new ArrayList<>(dataConfig.getStringList("assignment.description")),
                dataConfig.getInt("assignment.reward"));
        slayerTask.configureExperience(
            dataConfig.getInt("assignment.level", 1),
            dataConfig.getLong("assignment.kill-xp"),
            dataConfig.getLong("assignment.completion-xp"));
      }
      final Integer points = dataConfig.getInt("points");
      final Integer tasksCompleted = dataConfig.getInt("tasks-completed");

      if (kills == null || points == null || tasksCompleted == null) {
        Main.inst
            .getLogger()
            .severe("Failed to load player data, missing value (uuid=" + uuid + ")");
        return create(uuid);
      }

      // shop items
      final HashMap<Integer, Integer> shopItemsPurchased = new HashMap<>();
      if (dataConfig.isSet("shop-items-purchased")) {
        for (final String key :
            dataConfig.getConfigurationSection("shop-items-purchased").getKeys(false)) {
          try {
            final int id = Integer.parseInt(key);
            int amount = dataConfig.getInt("shop-items-purchased." + key);
            if (!dataConfig.isSet("shop-items-purchased." + key)) {
              amount = 0;
            }
            shopItemsPurchased.put(id, amount);
          } catch (final NumberFormatException e) {
            Main.inst
                .getLogger()
                .severe(
                    "Failed to load player data, shop id is not a number (uuid="
                        + uuid
                        + ", id="
                        + key
                        + ")");
            return create(uuid);
          }
        }
      }

      // entity kills
      final HashMap<Integer, Integer> entityKills = new HashMap<>();
      if (dataConfig.isSet("entity-kills")) {
        for (final String key : dataConfig.getConfigurationSection("entity-kills").getKeys(false)) {
          try {
            final int id = Integer.parseInt(key);
            int amount = dataConfig.getInt("entity-kills." + key);
            if (!dataConfig.isSet("entity-kills." + key)) {
              amount = 0;
            }
            entityKills.put(id, amount);
          } catch (final NumberFormatException e) {
            Main.inst
                .getLogger()
                .severe(
                    "Failed to load player data, mob type id is not a number (uuid="
                        + uuid
                        + ", id="
                        + key
                        + ")");
            return create(uuid);
          }
        }
      }

      // loaded
      final PlayerData data =
          new PlayerData(
              uuid, kills, slayerTask, points, tasksCompleted, shopItemsPurchased, entityKills);
      data.setExperience(dataConfig.getLong("slayer-experience", 0));
      data.restoreEncounterReceipts(dataConfig.getStringList("encounter-receipts"));
      data.setMasterId(dataConfig.getString("assignment.master"));
      if (slayerTask != null) {
        java.util.UUID assignmentId;
        try {
          assignmentId = java.util.UUID.fromString(dataConfig.getString("assignment.id", ""));
        } catch (final IllegalArgumentException e) {
          assignmentId =
              java.util.UUID.nameUUIDFromBytes(
                  (uuid + ":legacy:" + slayerTask.getId())
                      .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        data.restoreAssignmentIdentity(
            assignmentId, dataConfig.getLong("assignment.assigned-at", 0));
      }
      data.assignmentProfile.read(dataConfig);
      this.playerData.add(data);
      return data;
    }

    return create(uuid);
  }

  private SlayerTask getSlayerTask(final Integer id) {

    if (id == null) {
      return null;
    }
    for (final SlayerTask task : this.slayerTasks) {
      if (task.getId() == id) {
        return task;
      }
    }
    return null;
  }

  /**
   * Returns the save timer.
   *
   * @return save timer
   */
  public int getSaveTimer() {

    return saveTimer;
  }

  private PlayerData create(final UUID uuid) {

    final PlayerData data = new PlayerData(uuid);
    playerData.add(data);
    return data;
  }

  public void save() {

    for (final PlayerData data : this.playerData) {
      data.save();
    }
  }

  public ShopItem getShopItem(final int id) {

    for (final ShopItem shopItem : this.shopItems) {
      if (shopItem.id() == id) {
        return shopItem;
      }
    }
    return null;
  }

  /**
   * Returns the shop items.
   *
   * @return shop items
   */
  public ArrayList<ShopItem> getShopItems() {

    return this.shopItems;
  }
}
