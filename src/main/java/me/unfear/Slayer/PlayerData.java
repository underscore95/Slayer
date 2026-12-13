package me.unfear.Slayer;

import me.unfear.Slayer.mobtypes.MobType;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map.Entry;
import java.util.Random;
import java.util.UUID;

public class PlayerData {

  public static final Random RANDOM = new Random();

  private final UUID player;
  private final HashMap<Integer, Integer> shopItemsPurchased; // shop item id, purchases
  private final HashMap<Integer, Integer> entityKills;
  private int kills;
  private SlayerTask currentTask;
  private int points;
  private long experience;
  private int tasksCompleted;
  private boolean hasSentMessage = false; // this isn't saved intentionally, incase player forgets about the task

  public PlayerData(final UUID player, final int kills, final SlayerTask currentTask, final int points, final int tasksCompleted, final HashMap<Integer, Integer> shopItemsPurchased, final HashMap<Integer, Integer> entityKills) {

    super();
    this.player = player;
    this.kills = kills;
    this.currentTask = currentTask;
    this.points = points;
    this.tasksCompleted = tasksCompleted;
    this.shopItemsPurchased = shopItemsPurchased;
    this.entityKills = entityKills;
    for(final MobType type : Main.inst.getMobTypeLoader().getMobTypes()) {
      this.entityKills.putIfAbsent(type.getId(), 0);
    }
  }

  public PlayerData(final UUID player) {

    this(player, 0, null, 0, 0, new HashMap<>(), new HashMap<>());
  }

  public long getExperience() { return experience; }

  public void setExperience(final long experience) { this.experience = Math.max(0, experience); }

  public int getLevel() { return Main.inst.getSlayerLoader().getExperience().getLevel(experience); }

  public long getRemainingExperience() { return Main.inst.getSlayerLoader().getExperience().getRemainingExperience(experience); }

  public void addExperience(final long amount) { addExperience(amount, "GAMEPLAY"); }

  public void addExperience(long amount, final String source) {

    if(amount <= 0 || !Main.inst.getConfig().getBoolean("progression.enabled", true)) return;
    final int previous = getLevel();
    amount = Progression.boosted(this, amount);
    if(!Progression.change(this, experience + Math.min(amount, Long.MAX_VALUE - experience), source)) {
      return;
    }
    final Player online = Bukkit.getPlayer(player);
    if(online != null && getLevel() > previous) {
      online.sendMessage(Progression.message("level-up", "&aYour Slayer level is now %level%!")
                                 .replace("%level%", String.valueOf(getLevel())));
      if(Main.inst.getConfig().getBoolean("progression.level-up-sound", true)) {
        online.playSound(online.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
      }
    }
  }

  public HashMap<Integer, Integer> getEntityKills() {

    return this.entityKills;
  }

  public void incrementEntityKills(final int id) {

    this.entityKills.putIfAbsent(id, 0);
    this.entityKills.put(id, this.entityKills.get(id) + 1);
  }

  public HashMap<Integer, Integer> getShopItemsPurchased() {

    return this.shopItemsPurchased;
  }

  public int getKills() {

    return kills;
  }

  public void setKills(final int kills) {

    this.kills = kills;

    if(this.getCurrentTask() == null || this.kills < this.getCurrentTask().getKills() || hasSentMessage) {
      return;
    }

    final Player p = Bukkit.getPlayer(player);
    if(p == null) return;
    p.sendMessage(Main.inst.getLanguage().slayerComplete());
    this.hasSentMessage = true;
  }

  public SlayerTask getCurrentTask() {

    return currentTask;
  }

  public void setCurrentTask(final SlayerTask currentTask) {

    this.currentTask = currentTask;
    this.setKills(0);
    this.hasSentMessage = false;
  }

  public boolean completedCurrentTask() {

    return this.getCurrentTask() != null && this.getCurrentTask().getKills() <= this.kills;
  }

  public int getPoints() {

    return points;
  }

  public void setPoints(final int points) {

    this.points = points;
  }

  public int getTasksCompleted() {

    return tasksCompleted;
  }

  public void setTasksCompleted(final int tasksCompleted) {

    this.tasksCompleted = tasksCompleted;
  }

  public UUID getPlayer() {

    return player;
  }

  private Integer getCurrentTaskId() {

    final SlayerTask task = getCurrentTask();
    if(task == null) { return null; }
    return task.getId();
  }

  public int getReward() {

    if(currentTask == null) { return 0; }
    return currentTask.getReward();
  }

  public void save() {

    if(Bukkit.getPlayer(player) == null) { this.hasSentMessage = false; }

    final File file = new File(Main.inst.getDataFolder(), "data" + File.separator + player + ".yml");

    final FileConfiguration config = new YamlConfiguration();

    config.set("kills", kills);
    config.set("current-task", getCurrentTaskId());
    config.set("points", points);
    config.set("slayer-experience", experience);
    config.set("tasks-completed", tasksCompleted);

    for(final Entry<Integer, Integer> entry : shopItemsPurchased.entrySet()) {
      config.set("shop-items-purchased." + entry.getKey(), entry.getValue());
    }

    for(final Entry<Integer, Integer> entry : entityKills.entrySet()) {
      config.set("entity-kills." + entry.getKey(), entry.getValue());
    }

    java.nio.file.Path temp = null;
    try {
      java.nio.file.Files.createDirectories(file.toPath().getParent());
      temp = java.nio.file.Files.createTempFile(file.toPath().getParent(), "player-", ".tmp");
      config.save(temp.toFile());
      try {
        java.nio.file.Files.move(temp, file.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      } catch(final java.nio.file.AtomicMoveNotSupportedException e) {
        java.nio.file.Files.move(temp, file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      }
    } catch(final IOException e) { throw new java.io.UncheckedIOException(e); } finally {
      if(temp != null) {
        try { java.nio.file.Files.deleteIfExists(temp); } catch(final IOException ignored) { }
      }
    }
  }

  public void receiveTask(final Player player) {

    final ArrayList<SlayerTask> tasks = new ArrayList<>(Main.inst.getSlayerLoader().getSlayerTasks());
    if(Main.inst.getConfig().getBoolean("progression.enabled", true)) {
      tasks.removeIf(task->task.getRequiredLevel() > getLevel());
    }
    if(tasks.isEmpty()) {
      player.sendMessage(Progression.message("no-eligible-tasks", "&cNo eligible Slayer tasks are available."));
      return;
    }
    int i = -1;
    while(i == -1 || (tasks.get(i) == this.currentTask && tasks.size() > 1)) {
      i = RANDOM.nextInt(tasks.size()); // so the player doesn't get the same task 2x in a row
    }
    final SlayerTask task = tasks.get(i);
    this.setCurrentTask(task);

    player.sendMessage(Main.inst.getLanguage().slayerTask(task.getKills(), task.getMobType().getName()));
  }
}
