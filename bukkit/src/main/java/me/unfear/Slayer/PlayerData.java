package me.unfear.Slayer;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map.Entry;
import java.util.Random;
import java.util.UUID;
import me.unfear.Slayer.mobtypes.MobType;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * Maintains a player's Slayer assignment, points, experience, and reward state. Persists player
 * records through the plugin data directory.
 *
 * @author creatorfromhell
 */
public class PlayerData {

  public static final Random RANDOM = new Random();
  public final me.unfear.Slayer.assignment.AssignmentProfile assignmentProfile =
      new me.unfear.Slayer.assignment.AssignmentProfile();
  private final UUID player;
  private final HashMap<Integer, Integer> shopItemsPurchased; // shop item id, purchases
  private final HashMap<Integer, Integer> entityKills;
  private final java.util.Set<String> encounterReceipts = new java.util.HashSet<>();
  private int kills;
  private me.unfear.Slayer.assignment.SlayerAssignment assignment;
  private int points;
  private long experience;
  private int tasksCompleted;
  private boolean hasSentMessage =
      false; // this isn't saved intentionally, incase player forgets about the task

  public PlayerData(
      final UUID player,
      final int kills,
      final SlayerTask currentTask,
      final int points,
      final int tasksCompleted,
      final HashMap<Integer, Integer> shopItemsPurchased,
      final HashMap<Integer, Integer> entityKills) {

    super();
    this.player = player;
    this.kills = kills;
    this.assignment =
        currentTask == null
            ? null
            : new me.unfear.Slayer.assignment.SlayerAssignment(
                UUID.randomUUID(), System.currentTimeMillis(), null, currentTask);
    this.points = points;
    this.tasksCompleted = tasksCompleted;
    this.shopItemsPurchased = shopItemsPurchased;
    this.entityKills = entityKills;
    for (final MobType type : Main.inst.getMobTypeLoader().getMobTypes()) {
      this.entityKills.putIfAbsent(type.getId(), 0);
    }
  }

  public PlayerData(final UUID player) {

    this(player, 0, null, 0, 0, new HashMap<>(), new HashMap<>());
  }

  /**
   * Returns the assignment.
   *
   * @return assignment
   */
  public me.unfear.Slayer.assignment.SlayerAssignment getAssignment() {
    return assignment;
  }

  public void restoreAssignmentIdentity(final UUID id, final long time) {

    if (assignment != null) {
      assignment =
          new me.unfear.Slayer.assignment.SlayerAssignment(
              id, time, assignment.master(), assignment.task());
    }
  }

  /**
   * Returns the master id.
   *
   * @return master id
   */
  public String getMasterId() {
    return assignment == null ? null : assignment.master();
  }

  public void setMasterId(final String id) {

    if (assignment != null) assignment = assignment.withMaster(id);
  }

  public boolean hasEncounterReceipt(final UUID id) {
    return encounterReceipts.contains(id.toString());
  }

  public void restoreEncounterReceipts(final java.util.List<String> ids) {
    encounterReceipts.addAll(ids);
  }

  public void applyEncounterReward(
      final UUID id, final long reward, final long xp, final String source) {

    if (hasEncounterReceipt(id)) {
      save();
      return;
    }
    final int oldPoints = points;
    final long oldXp = experience;
    long target = oldXp;
    if (xp > 0 && Main.inst.getConfig().getBoolean("progression.enabled", true)) {
      final long boosted = Progression.boosted(this, xp);
      target =
          Math.max(
              oldXp,
              Math.min(
                  Main.inst.getConfig().getLong("progression.xp-cap", Long.MAX_VALUE),
                  oldXp + Math.min(boosted, Long.MAX_VALUE - oldXp)));
      if (target != oldXp) {
        final ExperienceChangeEvent event =
            new ExperienceChangeEvent(player, oldXp, target, source);
        Bukkit.getPluginManager().callEvent(event);
        if (experience != oldXp || points != oldPoints) {
          throw new IllegalStateException("Player changed during reward event");
        }
        if (event.isCancelled()) target = oldXp;
      }
    }
    points = (int) Math.min(Integer.MAX_VALUE, (long) oldPoints + Math.max(0, reward));
    experience = target;
    encounterReceipts.add(id.toString());
    try {
      save();
    } catch (final RuntimeException e) {
      points = oldPoints;
      experience = oldXp;
      encounterReceipts.remove(id.toString());
      throw e;
    }
    if (target != oldXp) {
      ProgressionExtras.changed(this, oldXp, source);
      final int previous = Progression.curve().getLevel(oldXp);
      if (previous != getLevel()) {
        Bukkit.getPluginManager().callEvent(new LevelChangeEvent(player, previous, getLevel()));
      }
      final Player online = Bukkit.getPlayer(player);
      if (online != null && Main.inst.getConfig().getBoolean("progression.auto-milestones", true)) {
        ProgressionExtras.milestones(online, this);
      }
    }
  }

  /**
   * Returns the experience.
   *
   * @return experience
   */
  public long getExperience() {
    return experience;
  }

  public void setExperience(final long experience) {
    this.experience = Math.max(0, experience);
  }

  /**
   * Returns the level.
   *
   * @return level
   */
  public int getLevel() {
    return Main.inst.getSlayerLoader().getExperience().getLevel(experience);
  }

  /**
   * Returns the remaining experience.
   *
   * @return remaining experience
   */
  public long getRemainingExperience() {
    return Main.inst.getSlayerLoader().getExperience().getRemainingExperience(experience);
  }

  public void addExperience(final long amount) {
    addExperience(amount, "GAMEPLAY");
  }

  public void addExperience(long amount, final String source) {

    if (amount <= 0 || !Main.inst.getConfig().getBoolean("progression.enabled", true)) return;
    final int previous = getLevel();
    amount = Progression.boosted(this, amount);
    if (!Progression.change(
        this, experience + Math.min(amount, Long.MAX_VALUE - experience), source)) {
      return;
    }
    final Player online = Bukkit.getPlayer(player);
    if (online != null && getLevel() > previous) {
      online.sendMessage(
          me.unfear.Slayer.Language.message(
                  "PROGRESSION.LEVEL_UP", "&aYour Slayer level is now %level%!")
              .replace("%level%", String.valueOf(getLevel())));
      if (Main.inst.getConfig().getBoolean("progression.level-up-sound", true)) {
        online.playSound(online.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
      }
    }
  }

  /**
   * Returns the entity kills.
   *
   * @return entity kills
   */
  public HashMap<Integer, Integer> getEntityKills() {

    return this.entityKills;
  }

  public void incrementEntityKills(final int id) {

    this.entityKills.putIfAbsent(id, 0);
    this.entityKills.put(id, this.entityKills.get(id) + 1);
  }

  /**
   * Returns the shop items purchased.
   *
   * @return shop items purchased
   */
  public HashMap<Integer, Integer> getShopItemsPurchased() {

    return this.shopItemsPurchased;
  }

  /**
   * Returns the kills.
   *
   * @return kills
   */
  public int getKills() {

    return kills;
  }

  public void setKills(final int kills) {

    this.kills = kills;

    if (this.getCurrentTask() == null
        || this.kills < this.getCurrentTask().getKills()
        || hasSentMessage) {
      return;
    }

    final Player p = Bukkit.getPlayer(player);
    if (p == null) return;
    p.sendMessage(Main.inst.getLanguage().slayerComplete());
    this.hasSentMessage = true;
  }

  /**
   * Returns the current task.
   *
   * @return current task
   */
  public SlayerTask getCurrentTask() {

    return assignment == null ? null : assignment.task();
  }

  public void setCurrentTask(final SlayerTask currentTask) {

    this.assignment =
        currentTask == null
            ? null
            : new me.unfear.Slayer.assignment.SlayerAssignment(
                UUID.randomUUID(), System.currentTimeMillis(), null, currentTask);
    this.setKills(0);
    this.hasSentMessage = false;
  }

  public void extendAssignment(final int extra) {

    final SlayerTask old = getCurrentTask();
    final SlayerTask next =
        new SlayerTask(
            old.getId(),
            old.getMobType(),
            Math.addExact(old.getKills(), extra),
            old.getName(),
            new java.util.ArrayList<>(old.getDescription()),
            old.getReward());
    next.configureExperience(
        old.getRequiredLevel(), old.getExperiencePerKill(), old.getCompletionExperience());
    assignment = assignment.withTask(next);
  }

  public boolean completedCurrentTask() {

    return this.getCurrentTask() != null && this.getCurrentTask().getKills() <= this.kills;
  }

  /**
   * Returns the points.
   *
   * @return points
   */
  public int getPoints() {

    return points;
  }

  public void setPoints(final int points) {

    this.points = points;
  }

  /**
   * Returns the tasks completed.
   *
   * @return tasks completed
   */
  public int getTasksCompleted() {

    return tasksCompleted;
  }

  public void setTasksCompleted(final int tasksCompleted) {

    this.tasksCompleted = tasksCompleted;
  }

  /**
   * Returns the player.
   *
   * @return player
   */
  public UUID getPlayer() {

    return player;
  }

  private Integer getCurrentTaskId() {

    final SlayerTask task = getCurrentTask();
    if (task == null) {
      return null;
    }
    return task.getId();
  }

  /**
   * Returns the reward.
   *
   * @return reward
   */
  public int getReward() {

    if (getCurrentTask() == null) {
      return 0;
    }
    return getCurrentTask().getReward();
  }

  public void save() {

    if (Bukkit.getPlayer(player) == null) {
      this.hasSentMessage = false;
    }

    final File file =
        new File(Main.inst.getDataFolder(), "data" + File.separator + player + ".yml");

    final FileConfiguration config = new YamlConfiguration();

    config.set("kills", kills);
    config.set("current-task", getCurrentTaskId());
    final SlayerTask currentTask = getCurrentTask();
    if (currentTask != null) {
      config.set("assignment.id", assignment.id().toString());
      config.set("assignment.assigned-at", assignment.assignedAt());
      config.set("assignment.master", getMasterId());
      config.set("assignment.mob", currentTask.getMobType().getId());
      config.set("assignment.kills", currentTask.getKills());
      config.set("assignment.name", currentTask.getName());
      config.set("assignment.description", currentTask.getDescription());
      config.set("assignment.reward", currentTask.getReward());
      config.set("assignment.level", currentTask.getRequiredLevel());
      config.set("assignment.kill-xp", currentTask.getExperiencePerKill());
      config.set("assignment.completion-xp", currentTask.getCompletionExperience());
    }
    config.set("encounter-receipts", new java.util.ArrayList<>(encounterReceipts));
    config.set("points", points);
    config.set("slayer-experience", experience);
    config.set("tasks-completed", tasksCompleted);
    assignmentProfile.write(config);

    for (final Entry<Integer, Integer> entry : shopItemsPurchased.entrySet()) {
      config.set("shop-items-purchased." + entry.getKey(), entry.getValue());
    }

    for (final Entry<Integer, Integer> entry : entityKills.entrySet()) {
      config.set("entity-kills." + entry.getKey(), entry.getValue());
    }

    java.nio.file.Path temp = null;
    try {
      java.nio.file.Files.createDirectories(file.toPath().getParent());
      temp = java.nio.file.Files.createTempFile(file.toPath().getParent(), "player-", ".tmp");
      config.save(temp.toFile());
      try (final var channel =
          java.nio.channels.FileChannel.open(temp, java.nio.file.StandardOpenOption.WRITE)) {
        channel.force(true);
      }
      try {
        java.nio.file.Files.move(
            temp,
            file.toPath(),
            java.nio.file.StandardCopyOption.ATOMIC_MOVE,
            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      } catch (final java.nio.file.AtomicMoveNotSupportedException e) {
        java.nio.file.Files.move(
            temp, file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (final IOException e) {
      throw new java.io.UncheckedIOException(e);
    } finally {
      if (temp != null) {
        try {
          java.nio.file.Files.deleteIfExists(temp);
        } catch (final IOException ignored) {
        }
      }
    }
  }

  public void receiveTask(final Player player) {

    if (Main.inst.getMasters().get("default") != null) {
      Main.inst.getMasters().assign(player, this, "default");
    } else {
      me.unfear.Slayer.master.MasterMenu.open(player, 0);
    }
  }
}
