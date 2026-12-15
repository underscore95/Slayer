package me.unfear.Slayer.encounter;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.unlock.UnlockService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Coordinates encounter definitions, spawning, combat, rewards, and arena sessions.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class EncounterService implements Listener, CommandExecutor {

  private final Main plugin;
  private final NamespacedKey marker;
  private final Map<String, Definition> definitions = new LinkedHashMap<>();
  private final Map<UUID, Active> active = new HashMap<>();
  private final Map<UUID, Long> cooldowns = new HashMap<>();
  private final Map<String, ArenaProvider> arenas = new HashMap<>();
  private final Map<String, org.bukkit.plugin.Plugin> providerOwners = new HashMap<>(),
      abilityOwners = new HashMap<>(),
      arenaOwners = new HashMap<>();
  private final Map<UUID, ArenaProvider.Session> sessions = new HashMap<>();
  private final Map<String, EncounterProvider> providers = new HashMap<>();
  private final Map<String, EncounterAbility> abilities = new HashMap<>();
  private final Map<UUID, Map<String, Long>> timers = new HashMap<>();
  private final Map<UUID, Set<String>> fired = new HashMap<>();
  private final YamlConfiguration records;
  private final File recordsFile;
  private final RecordWriter writer;
  private final RewardJournal journal;
  private final ArenaReturns returns;
  private final PrivateArenaProvider privateArenas;
  private final Set<UUID> delivering = new HashSet<>();

  public EncounterService(final Main plugin) {

    this.plugin = plugin;
    marker = new NamespacedKey(plugin, "encounter");
    recordsFile = new File(plugin.getDataFolder(), "encounter-records.yml");
    records = YamlConfiguration.loadConfiguration(recordsFile);
    writer = new RecordWriter(recordsFile.toPath(), plugin.getLogger());
    journal = new RewardJournal(new File(plugin.getDataFolder(), "encounter-rewards").toPath());
    returns = new ArenaReturns(plugin);
    privateArenas = new PrivateArenaProvider(plugin);
    registerArena(plugin, "private-world", privateArenas);
    registerArena(plugin, "reserved", new ReservedArenaProvider());
    registerProvider(
        "bukkit",
        (location, type, template) ->
            (LivingEntity) location.getWorld().spawnEntity(location, type));
    registerProvider(
        "mythicmobs",
        (location, type, template) -> {
          final var mythic = Bukkit.getPluginManager().getPlugin("MythicMobs");
          if (mythic == null || !mythic.isEnabled()) return null;
          try {
            final Object helper = mythic.getClass().getMethod("getAPIHelper").invoke(mythic);
            final Object entity =
                helper
                    .getClass()
                    .getMethod("spawnMythicMob", String.class, Location.class)
                    .invoke(helper, template, location);
            if (entity instanceof final LivingEntity living) return living;
            if (entity instanceof final Entity other) other.remove();
            return null;
          } catch (final ReflectiveOperationException ex) {
            throw new IllegalStateException("Unsupported MythicMobs API", ex);
          }
        });
    registerAbility(
        "strike",
        (owner, mob, settings) -> {
          if (owner.getWorld().equals(mob.getWorld())
              && owner.getLocation().distanceSquared(mob.getLocation()) <= 64) {
            owner.damage(Math.max(0, Math.min(40, settings.getDouble("damage", 4))), mob);
          }
        });
    registerAbility(
        "slow",
        (owner, mob, settings) ->
            owner.addPotionEffect(
                new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.getByName("SLOW"),
                    Math.max(1, Math.min(600, settings.getInt("ticks", 60))),
                    Math.max(0, Math.min(4, settings.getInt("amplifier", 0))))));
    registerAbility(
        "heal",
        (owner, mob, settings) -> {
          final var health = mob.getAttribute(attribute("MAX_HEALTH"));
          if (health != null) {
            mob.setHealth(
                Math.min(
                    health.getValue(),
                    mob.getHealth() + Math.max(0, settings.getDouble("amount", 10))));
          }
        });
    registerAbility(
        "message",
        (owner, mob, settings) ->
            owner.sendMessage(
                ChatColor.translateAlternateColorCodes(
                    '&',
                    settings.getString(
                        "message",
                        me.unfear.Slayer.Language.message(
                            "ENCOUNTERS.PHASE_DEFAULT", "&cThe encounter grows stronger!")))));
  }

  public void registerArena(
      final org.bukkit.plugin.Plugin owner, final String id, final ArenaProvider provider) {

    Objects.requireNonNull(owner);
    if (arenas.putIfAbsent(id, Objects.requireNonNull(provider)) != null) {
      throw new IllegalArgumentException("Duplicate arena: " + id);
    }
    arenaOwners.put(id, owner);
  }

  public void registerProvider(
      final org.bukkit.plugin.Plugin owner, final String id, final EncounterProvider provider) {

    Objects.requireNonNull(owner);
    registerProvider(id, provider);
    providerOwners.put(id, owner);
  }

  public void registerAbility(
      final org.bukkit.plugin.Plugin owner, final String id, final EncounterAbility ability) {

    Objects.requireNonNull(owner);
    registerAbility(id, ability);
    abilityOwners.put(id, owner);
  }

  private void release(final UUID id) {

    final ArenaProvider.Session session = sessions.remove(id);
    if (session != null) {
      try {
        session.close();
      } catch (final RuntimeException ex) {
        plugin
            .getLogger()
            .warning(
                me.unfear.Slayer.Language.message(
                        "ENCOUNTER_DIAGNOSTICS.ARENA_CLEANUP_FAILED", "Arena cleanup failed: ")
                    + ex.getMessage());
      }
    }
  }

  @EventHandler
  public void providerDisabled(final org.bukkit.event.server.PluginDisableEvent event) {

    final var owner = event.getPlugin();
    for (final var a : new ArrayList<>(active.values())) {
      if (providerOwners.get(a.definition.provider) == owner
          || arenaOwners.get(a.definition.arenaProvider) == owner) {
        active.remove(a.entity.getUniqueId());
        a.bar.removeAll();
        a.entity.remove();
        release(a.entity.getUniqueId());
        fired.remove(a.entity.getUniqueId());
        timers.remove(a.entity.getUniqueId());
      }
    }
    providerOwners
        .entrySet()
        .removeIf(
            e -> {
              if (e.getValue() != owner) return false;
              providers.remove(e.getKey());
              return true;
            });
    abilityOwners
        .entrySet()
        .removeIf(
            e -> {
              if (e.getValue() != owner) return false;
              abilities.remove(e.getKey());
              return true;
            });
    arenaOwners
        .entrySet()
        .removeIf(
            e -> {
              if (e.getValue() != owner) return false;
              arenas.remove(e.getKey());
              return true;
            });
  }

  public void registerProvider(final String id, final EncounterProvider provider) {

    if (providers.putIfAbsent(id, Objects.requireNonNull(provider)) != null) {
      throw new IllegalArgumentException("Duplicate provider: " + id);
    }
  }

  public void unregisterProvider(final String id) {
    if (!id.equals("bukkit") && !id.equals("mythicmobs")) providers.remove(id);
  }

  public void registerAbility(final String id, final EncounterAbility ability) {

    if (abilities.putIfAbsent(id, Objects.requireNonNull(ability)) != null) {
      throw new IllegalArgumentException("Duplicate ability: " + id);
    }
  }

  public void unregisterAbility(final String id) {
    abilities.remove(id);
  }

  private void persist() {
    writer.submit(records.saveToString());
  }

  private boolean event(final Player p, final String id, final String action) {

    final EncounterEvent event = new EncounterEvent(p, id, action);
    Bukkit.getPluginManager().callEvent(event);
    return !event.isCancelled();
  }

  private Attribute attribute(final String name) {

    try {
      return (Attribute) Attribute.class.getField(name).get(null);
    } catch (final ReflectiveOperationException ex) {
      try {
        return (Attribute) Attribute.class.getField("GENERIC_" + name).get(null);
      } catch (final ReflectiveOperationException failure) {
        throw new IllegalStateException(failure);
      }
    }
  }

  public void reload() {

    final File file = new File(plugin.getDataFolder(), "encounters.yml");
    if (!file.exists()) plugin.saveResource("encounters.yml", false);
    final ConfigurationSection root =
        YamlConfiguration.loadConfiguration(file).getConfigurationSection("encounters");
    definitions.keySet().forEach(id -> plugin.getUnlocks().unregister("slayer:encounter/" + id));
    definitions.clear();
    if (root == null) return;
    for (final String id : root.getKeys(false)) {
      try {
        if (!id.matches("[a-z0-9_-]+")
            || Set.of("assign", "assignment", "abandon", "stats", "collection", "menu", "log")
                .contains(id)) {
          throw new IllegalArgumentException("Invalid or reserved encounter ID");
        }
        final ConfigurationSection s = Objects.requireNonNull(root.getConfigurationSection(id));
        if (!s.getBoolean("enabled", true)) continue;
        final EntityType type = EntityType.valueOf(s.getString("entity", "ZOMBIE"));
        if (type.getEntityClass() == null
            || !Mob.class.isAssignableFrom(type.getEntityClass())
            || !type.isSpawnable()) {
          throw new IllegalArgumentException("Not a spawnable mob");
        }
        final double chance = s.getDouble("chance", .01),
            health = s.getDouble("health", 80),
            damage = s.getDouble("damage", 8);
        if (!Double.isFinite(chance)
            || chance < 0
            || chance > 1
            || !Double.isFinite(health)
            || health < 1
            || health > 1024
            || !Double.isFinite(damage)
            || damage < 0
            || damage > 100) {
          throw new IllegalArgumentException("Invalid combat settings");
        }
        final Definition d =
            new Definition(
                id,
                s.getBoolean("boss"),
                s.getString("name", id),
                type,
                s.getInt("task", -1),
                chance,
                health,
                damage,
                Math.max(0, s.getLong("xp", 100)),
                Math.max(0, s.getInt("points", 10)),
                Math.max(10, s.getInt("duration-seconds", 180)),
                Math.max(0, s.getInt("cooldown-seconds", 60)),
                List.copyOf(s.getStringList("drops")),
                UnlockService.Requirement.read(s, 1),
                s.getString("provider", "bukkit"),
                s.getString("template", ""),
                s.getConfigurationSection("phases"),
                Math.max(0, s.getInt("summon-cost")),
                Math.max(0, s.getInt("assignment-kills")),
                Math.max(0, s.getInt("assignment-reward")),
                s.getString("arena.world", ""),
                s.getDouble("arena.x"),
                s.getDouble("arena.y"),
                s.getDouble("arena.z"),
                Math.max(0, s.getDouble("arena.radius", 32)),
                s.getConfigurationSection("recurring"),
                killRequirements(s),
                s.getString("arena.provider", ""),
                s.getConfigurationSection("arena"),
                s.getConfigurationSection("milestones"));
        plugin
            .getUnlocks()
            .register(
                new UnlockService.Unlock(
                    "slayer:encounter/" + id,
                    d.boss ? "BOSS" : "SUPERIOR_MONSTER",
                    d.name,
                    d.requirement,
                    (player, data) ->
                        d.requiredKills.entrySet().stream()
                            .allMatch(
                                e -> kills(player.getUniqueId(), e.getKey()) >= e.getValue())));
        definitions.put(id, d);
      } catch (final RuntimeException ex) {
        plugin
            .getLogger()
            .warning(
                me.unfear.Slayer.Language.message(
                        "ENCOUNTER_DIAGNOSTICS.INVALID_ENCOUNTER", "Invalid encounter ")
                    + id
                    + ": "
                    + ex.getMessage());
      }
    }
  }

  private boolean eligible(final Definition d, final Player p, final PlayerData data) {

    return plugin.getUnlocks().allows("slayer:encounter/" + d.id, p, data)
        && (d.task < 0
            || (data.getCurrentTask() != null && data.getCurrentTask().getId() == d.task));
  }

  public void onTaskKill(final Player p, final PlayerData data, final Location location) {

    for (final Definition d : definitions.values()) {
      if (!d.boss
          && eligible(d, p, data)
          && ThreadLocalRandom.current().nextDouble() < d.chance
          && spawn(d, p, location)) {
        return;
      }
    }
  }

  private String blocker(
      final Definition d, final Player p, final PlayerData data, final Location location) {

    final UUID id = p.getUniqueId();
    if (d == null || !d.boss) return "unknown";
    if (plugin.getConfig().getBoolean("progression.enabled", true)
        && data.getLevel() < d.requirement.level()) {
      return "level";
    }
    if (data.getTasksCompleted() < d.requirement.completed()) return "tasks";
    if (!eligible(d, p, data)) return "requirements";
    if (pending(id)) return "reward";
    if (returns.pending(p)) return "return";
    if (active.values().stream().anyMatch(a -> a.owner.equals(id))) return "active";
    if (active.size() >= 32) return "capacity";
    if (Math.max(cooldowns.getOrDefault(id, 0L), records.getLong(id + ".cooldown"))
        > System.currentTimeMillis()) {
      return "cooldown";
    }
    if (location.getWorld() == null || location.getWorld().getDifficulty() == Difficulty.PEACEFUL) {
      return "difficulty";
    }
    if (data.getPoints() < d.cost) return "points";
    if (d.arenaProvider.isEmpty() && (!inside(d, p.getLocation()) || !inside(d, location))) {
      return "arena";
    }
    if (!providers.containsKey(d.provider)
        || (!d.arenaProvider.isEmpty() && !arenas.containsKey(d.arenaProvider))) {
      return "provider";
    }
    return null;
  }

  private void explain(final Player p, final Definition d, final String reason) {

    final String message =
        me.unfear.Slayer.Language.message("encounter-block-" + reason, "&cEncounter: " + reason);
    p.sendMessage(
        message
            .replace("%level%", d == null ? "?" : String.valueOf(d.requirement.level()))
            .replace("%tasks%", d == null ? "?" : String.valueOf(d.requirement.completed()))
            .replace(
                "%seconds%",
                String.valueOf(
                    Math.max(
                        0,
                        (Math.max(
                                    cooldowns.getOrDefault(p.getUniqueId(), 0L),
                                    records.getLong(p.getUniqueId() + ".cooldown"))
                                - System.currentTimeMillis()
                                + 999)
                            / 1000))));
  }

  private boolean spawn(final Definition d, final Player p, final Location location) {

    if (pending(p.getUniqueId()) || returns.pending(p)) return false;
    if (active.size() >= 32
        || active.values().stream().anyMatch(a -> a.owner.equals(p.getUniqueId()))
        || Math.max(
                cooldowns.getOrDefault(p.getUniqueId(), 0L),
                records.getLong(p.getUniqueId() + ".cooldown"))
            > System.currentTimeMillis()) {
      return false;
    }
    if (location.getWorld() == null || location.getWorld().getDifficulty() == Difficulty.PEACEFUL) {
      return false;
    }
    final PlayerData data = plugin.getSlayerLoader().getPlayerData(p.getUniqueId());
    if (d.boss
        && (data.getPoints() < d.cost
            || (d.arenaProvider.isEmpty()
                && (!inside(d, p.getLocation()) || !inside(d, location))))) {
      return false;
    }
    final EncounterProvider provider = providers.get(d.provider);
    if (provider == null || !event(p, d.id, "SPAWN")) return false;
    ArenaProvider.Session session = null;
    final LivingEntity mob;
    try {
      if (!d.arenaProvider.isEmpty()) {
        final ArenaProvider arena = arenas.get(d.arenaProvider);
        if (arena == null) return false;
        returns.capture(p);
        session = arena.open(p, location.clone(), d.arenaSettings);
        if (session == null) {
          returns.restore(p);
          return false;
        }
        if (!session.contains(p.getLocation()) || !session.contains(session.spawn())) {
          session.close();
          return false;
        }
      }
      mob = provider.spawn(session == null ? location : session.spawn(), d.type, d.template);
    } catch (final RuntimeException ex) {
      if (session != null) session.close();
      plugin
          .getLogger()
          .warning(
              me.unfear.Slayer.Language.message(
                      "ENCOUNTER_DIAGNOSTICS.PROVIDER_FAILED", "Provider failed: ")
                  + ex.getMessage());
      return false;
    }
    if (mob == null) {
      if (session != null) session.close();
      return false;
    }
    if (!mob.isValid()) {
      mob.remove();
      if (session != null) session.close();
      return false;
    }
    try {
      mob.getPersistentDataContainer().set(marker, PersistentDataType.STRING, d.id);
      mob.setPersistent(false);
      mob.setCustomName(ChatColor.translateAlternateColorCodes('&', d.name));
      mob.setCustomNameVisible(true);
      final var health = mob.getAttribute(attribute("MAX_HEALTH"));
      if (health == null) throw new IllegalStateException("No health attribute");
      health.setBaseValue(d.health);
      mob.setHealth(health.getValue());
      final var attack = mob.getAttribute(attribute("ATTACK_DAMAGE"));
      if (attack != null) attack.setBaseValue(d.damage);
      if (mob instanceof final Mob m) m.setTarget(p);
      final BossBar bar =
          Bukkit.createBossBar(
              mob.getCustomName(), d.boss ? BarColor.RED : BarColor.PURPLE, BarStyle.SOLID);
      bar.addPlayer(p);
      active.put(
          mob.getUniqueId(),
          new Active(
              d, p.getUniqueId(), mob, System.currentTimeMillis() + d.duration * 1000L, bar));
      if (session != null) sessions.put(mob.getUniqueId(), session);
      cooldowns.put(p.getUniqueId(), System.currentTimeMillis() + d.cooldown * 1000L);
      records.set(p.getUniqueId() + ".cooldown", cooldowns.get(p.getUniqueId()));
      if (d.boss && d.cost > 0) {
        data.setPoints(data.getPoints() - d.cost);
        data.save();
      }
      persist();
      p.sendMessage(
          me.unfear.Slayer.Language.message(
              "ENCOUNTERS.SPAWN", "&cA Slayer encounter has appeared!"));
      return true;
    } catch (final RuntimeException ex) {
      final Active failed = active.remove(mob.getUniqueId());
      if (failed != null) failed.bar.removeAll();
      if (sessions.containsKey(mob.getUniqueId())) {
        release(mob.getUniqueId());
      } else if (session != null) session.close();
      mob.remove();
      plugin
          .getLogger()
          .warning(
              me.unfear.Slayer.Language.message(
                      "ENCOUNTER_DIAGNOSTICS.ENCOUNTER_SPAWN_FAILED", "Encounter spawn failed: ")
                  + ex.getMessage());
      return false;
    }
  }

  /** Returns an encounter combat context only for its active owner. */
  public String[] combatTarget(final Player player, final Entity entity) {

    final Active a = active.get(entity.getUniqueId());
    return a != null && a.owner.equals(player.getUniqueId())
        ? new String[] {a.definition.boss ? "boss" : "superior", a.definition.id}
        : null;
  }

  public boolean handleDeath(final EntityDeathEvent event) {

    final LivingEntity mob = event.getEntity();
    if (!mob.getPersistentDataContainer().has(marker, PersistentDataType.STRING)) return false;
    event.getDrops().clear();
    event.setDroppedExp(0);
    final Active a = active.remove(mob.getUniqueId());
    if (a == null) return true;
    a.bar.removeAll();
    Bukkit.getScheduler().runTask(plugin, () -> release(mob.getUniqueId()));
    fired.remove(mob.getUniqueId());
    timers.remove(mob.getUniqueId());
    final Player p = mob.getKiller();
    if (p == null || !p.getUniqueId().equals(a.owner)) return true;
    if (!event(p, a.definition.id, "REWARD")) return true;
    final String path = a.owner + ".kills." + a.definition.id;
    final int count = (int) Math.min(Integer.MAX_VALUE, 1L + records.getInt(path));
    final YamlConfiguration plan = new YamlConfiguration();
    plan.set("owner", a.owner.toString());
    plan.set("encounter", a.definition.id);
    plan.set(
        "xp",
        plugin.getArsenal().encounterXp(p, a.definition.xp, a.definition.id, a.definition.boss));
    plan.set("source", a.definition.boss ? "BOSS" : "SUPERIOR");
    plan.set("count", count);
    long points = a.definition.points;
    final String assignment = a.owner + ".assignment";
    if (a.definition.boss && a.definition.id.equals(records.getString(assignment + ".id"))) {
      final int progress = records.getInt(assignment + ".kills") + 1;
      plan.set("assignment-progress", progress);
      if (progress >= records.getInt(assignment + ".target")) {
        plan.set("assignment-complete", true);
        points += Math.max(0, records.getInt(assignment + ".reward"));
      }
    }
    final List<Integer> claims = new ArrayList<>();
    if (a.definition.milestones != null) {
      for (final String key : a.definition.milestones.getKeys(false)) {
        try {
          final int threshold = Integer.parseInt(key);
          if (threshold <= 0
              || count < threshold
              || records.getBoolean(a.owner + ".milestones." + a.definition.id + "." + threshold)
              || claims.contains(threshold)) {
            continue;
          }
          claims.add(threshold);
          points =
              Math.min(
                  Integer.MAX_VALUE,
                  points + Math.max(0, a.definition.milestones.getInt(key + ".points")));
        } catch (final NumberFormatException ex) {
          plugin
              .getLogger()
              .warning(
                  me.unfear.Slayer.Language.message(
                          "ENCOUNTER_DIAGNOSTICS.INVALID_ENCOUNTER_MILESTONE",
                          "Invalid encounter milestone: ")
                      + key);
        }
      }
    }
    plan.set("claims", claims);
    plan.set("points", Math.min(Integer.MAX_VALUE, points));
    final List<String> drops = new ArrayList<>();
    for (final String drop : a.definition.drops) {
      try {
        final String[] parts = drop.split(":");
        final boolean custom = parts[0].startsWith("@");
        final Material material = custom ? null : Material.valueOf(parts[0]);
        final int amount = Integer.parseInt(parts[1]);
        final double chance = Double.parseDouble(parts[2]);
        if ((custom
                ? plugin.getArsenal().validComponent(parts[0].substring(1), amount)
                : material.isItem() && !material.isAir() && amount <= material.getMaxStackSize())
            && amount > 0
            && amount <= 64
            && chance >= 0
            && chance <= 1
            && ThreadLocalRandom.current().nextDouble() < chance) {
          drops.add(parts[0] + ":" + amount);
        }
      } catch (final RuntimeException ex) {
        plugin
            .getLogger()
            .warning(
                me.unfear.Slayer.Language.message(
                        "ENCOUNTER_DIAGNOSTICS.INVALID_ENCOUNTER_DROP", "Invalid encounter drop: ")
                    + drop);
      }
    }
    for (int i = 0; i < drops.size(); ) {
      final String[] parts = drops.get(i).split(":");
      try {
        if (parts[0].startsWith("@")) {
          plan.set(
              "component-items." + i,
              plugin
                  .getArsenal()
                  .createComponent(parts[0].substring(1), Integer.parseInt(parts[1])));
        }
        i++;
      } catch (final RuntimeException ex) {
        plugin.getLogger().warning("Arsenal component creation failed: " + parts[0]);
        drops.remove(i);
      }
    }
    plan.set("drops", drops);
    for (final String drop : drops) {
      final String[] parts = drop.split(":");
      final String key = "loot-totals." + parts[0];
      final long previous =
          plan.contains(key)
              ? plan.getLong(key)
              : records.getLong(a.owner + ".loot." + a.definition.id + "." + parts[0]);
      plan.set(key, Math.min(Integer.MAX_VALUE, previous + Integer.parseInt(parts[1])));
    }
    try {
      journal.create(mob.getUniqueId(), plan.saveToString());
      deliver(p, mob.getUniqueId());
    } catch (final Exception ex) {
      plugin
          .getLogger()
          .severe(
              me.unfear.Slayer.Language.message(
                      "ENCOUNTER_DIAGNOSTICS.ENCOUNTER_REWARD_REQUIRES_RECOVERY",
                      "Encounter reward requires recovery: ")
                  + mob.getUniqueId()
                  + ": "
                  + ex);
    }
    return true;
  }

  private boolean pending(final UUID owner) {

    try {
      for (final UUID id : journal.ids()) {
        if (owner.toString().equals(readPlan(id).getString("owner"))) return true;
      }
      return false;
    } catch (final Exception ex) {
      plugin
          .getLogger()
          .severe(
              me.unfear.Slayer.Language.message(
                      "ENCOUNTER_DIAGNOSTICS.CANNOT_INSPECT_REWARD_JOURNAL",
                      "Cannot inspect reward journal: ")
                  + ex);
      return true;
    }
  }

  private YamlConfiguration readPlan(final UUID id) throws Exception {

    final YamlConfiguration plan = new YamlConfiguration();
    plan.loadFromString(journal.payload(id));
    return plan;
  }

  private void deliver(final Player p, final UUID id) throws Exception {

    if (!delivering.add(p.getUniqueId())) return;
    try {
      final YamlConfiguration plan = readPlan(id);
      final String owner = p.getUniqueId().toString();
      if (!owner.equals(plan.getString("owner"))) return;
      final String encounter = plan.getString("encounter");
      final List<String> drops = plan.getStringList("drops");
      final int total = 2 + drops.size();
      while (journal.step(id) < total) {
        final int step = journal.step(id);
        if (!journal.begin(id)
            && step != total - 1
            && !(step == 0
                && plugin
                    .getSlayerLoader()
                    .getPlayerData(p.getUniqueId())
                    .hasEncounterReceipt(id))) {
          p.sendMessage(
              me.unfear.Slayer.Language.message(
                  "ENCOUNTERS.REWARD_PENDING", "&cAn encounter reward is awaiting recovery."));
          return;
        }
        if (step == 0) {
          final PlayerData data = plugin.getSlayerLoader().getPlayerData(p.getUniqueId());
          data.applyEncounterReward(
              id, plan.getLong("points"), plan.getLong("xp"), plan.getString("source"));
        } else if (step <= drops.size()) {
          final String[] parts = drops.get(step - 1).split(":");
          final ItemStack reward =
              parts[0].startsWith("@")
                  ? Objects.requireNonNull(
                          plan.getItemStack("component-items." + (step - 1)),
                          "Missing component snapshot")
                      .clone()
                  : new ItemStack(Material.valueOf(parts[0]), Integer.parseInt(parts[1]));
          final Inventory inventory = p.getInventory();
          final Inventory simulation = Bukkit.createInventory(null, 36);
          simulation.setContents(
              Arrays.stream(p.getInventory().getStorageContents())
                  .map(item -> item == null ? null : item.clone())
                  .toArray(ItemStack[]::new));
          if (!simulation.addItem(reward.clone()).isEmpty()) {
            journal.resolve(id, false);
            p.sendMessage(
                me.unfear.Slayer.Language.message(
                    "ENCOUNTERS.INVENTORY_FULL",
                    "&eFree inventory space to receive your encounter reward."));
            return;
          }
          final ItemStack[] before =
              Arrays.stream(p.getInventory().getStorageContents())
                  .map(item -> item == null ? null : item.clone())
                  .toArray(ItemStack[]::new);
          if (!inventory.addItem(reward).isEmpty()) {
            p.getInventory().setStorageContents(before);
            journal.resolve(id, false);
            return;
          }
          p.saveData();
        } else {
          records.set(owner + ".kills." + encounter, plan.getInt("count"));
          if (plan.getBoolean("assignment-complete")) {
            records.set(owner + ".assignment", null);
          } else if (plan.contains("assignment-progress")) {
            records.set(owner + ".assignment.kills", plan.getInt("assignment-progress"));
          }
          for (final int claim : plan.getIntegerList("claims")) {
            records.set(owner + ".milestones." + encounter + "." + claim, true);
          }
          final ConfigurationSection totals = plan.getConfigurationSection("loot-totals");
          if (totals != null) {
            for (final String material : totals.getKeys(false)) {
              records.set(owner + ".loot." + encounter + "." + material, totals.getLong(material));
            }
          }
          writer.flush(records.saveToString());
        }
        journal.advance(id);
      }
      journal.remove(id);
      p.sendMessage(
          me.unfear.Slayer.Language.message("ENCOUNTERS.VICTORY", "&aSlayer encounter defeated!"));
    } finally {
      delivering.remove(p.getUniqueId());
    }
  }

  @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
  public void isolateArena(final org.bukkit.event.player.PlayerTeleportEvent event) {

    if (event.getTo() != null
        && !privateArenas.permits(event.getPlayer(), event.getTo().getWorld())) {
      event.setCancelled(true);
      event
          .getPlayer()
          .sendMessage(
              me.unfear.Slayer.Language.message(
                  "ENCOUNTERS.ARENA_PRIVATE", "&cThis arena is private."));
    }
  }

  @EventHandler(priority = EventPriority.HIGHEST)
  public void respawnArena(final org.bukkit.event.player.PlayerRespawnEvent event) {

    try {
      final Location destination = returns.destination(event.getPlayer());
      if (destination != null) event.setRespawnLocation(destination);
    } catch (final Exception ex) {
      plugin
          .getLogger()
          .warning(
              me.unfear.Slayer.Language.message(
                      "ENCOUNTER_DIAGNOSTICS.ARENA_RESPAWN_RECOVERY", "Arena respawn recovery: ")
                  + ex);
    }
  }

  @EventHandler
  public void quitArena(final org.bukkit.event.player.PlayerQuitEvent event) {

    final UUID owner = event.getPlayer().getUniqueId();
    for (final Active a : new ArrayList<>(active.values())) {
      if (a.owner.equals(owner)) {
        final UUID id = a.entity.getUniqueId();
        active.remove(id);
        a.bar.removeAll();
        a.entity.remove();
        fired.remove(id);
        timers.remove(id);
        release(id);
      }
    }
  }

  private void evacuate(final Player p) {

    returns.restore(p);
    if (privateArenas.permits(p, p.getWorld())) return;
    for (final World world : Bukkit.getWorlds()) {
      if (privateArenas.permits(p, world) && p.teleport(world.getSpawnLocation())) {
        p.saveData();
        return;
      }
    }
  }

  @EventHandler
  public void changedWorld(final org.bukkit.event.player.PlayerChangedWorldEvent event) {

    final Player p = event.getPlayer();
    if (!privateArenas.permits(p, p.getWorld())) {
      Bukkit.getScheduler()
          .runTask(
              plugin,
              () -> {
                if (p.isOnline() && !p.isDead() && !privateArenas.permits(p, p.getWorld()))
                  evacuate(p);
              });
    }
  }

  @EventHandler
  public void recover(final org.bukkit.event.player.PlayerJoinEvent event) {

    Bukkit.getScheduler()
        .runTask(
            plugin,
            () -> {
              final Player p = event.getPlayer();
              if (!p.isOnline()) return;
              returns.restore(p);
              if (!privateArenas.permits(p, p.getWorld())) evacuate(p);
              try {
                for (final UUID id : journal.ids()) {
                  if (p.getUniqueId().toString().equals(readPlan(id).getString("owner")))
                    deliver(p, id);
                }
              } catch (final Exception ex) {
                plugin
                    .getLogger()
                    .warning(
                        me.unfear.Slayer.Language.message(
                                "ENCOUNTER_DIAGNOSTICS.REWARD_RECOVERY", "Reward recovery: ")
                            + ex);
              }
            });
  }

  @EventHandler(ignoreCancelled = true)
  public void damage(final EntityDamageByEntityEvent event) {

    final Active a = active.get(event.getEntity().getUniqueId());
    if (a == null) return;
    final Entity damager = event.getDamager();
    final Object attacker =
        damager instanceof final Projectile projectile ? projectile.getShooter() : damager;
    if (!(attacker instanceof final Player p) || !p.getUniqueId().equals(a.owner)) {
      event.setCancelled(true);
    }
  }

  public void tick() {

    for (final Player player : Bukkit.getOnlinePlayers()) {
      if (!player.isDead() && !privateArenas.permits(player, player.getWorld())) evacuate(player);
    }
    privateArenas.cleanup();
    for (final Player player : Bukkit.getOnlinePlayers()) {
      if (!player.isDead()
          && active.values().stream().noneMatch(a -> a.owner.equals(player.getUniqueId()))) {
        returns.restore(player);
      }
    }
    final long now = System.currentTimeMillis();
    cooldowns.values().removeIf(t -> t <= now);
    for (final Active a : new ArrayList<>(active.values())) {
      if (!active.containsKey(a.entity.getUniqueId())) continue;
      final Player p = Bukkit.getPlayer(a.owner);
      if (p == null
          || p.isDead()
          || !a.entity.isValid()
          || a.entity.isDead()
          || now >= a.expires
          || !p.getWorld().equals(a.entity.getWorld())
          || !insideActive(a, p.getLocation())
          || !insideActive(a, a.entity.getLocation())) {
        a.bar.removeAll();
        fired.remove(a.entity.getUniqueId());
        timers.remove(a.entity.getUniqueId());
        a.entity.remove();
        release(a.entity.getUniqueId());
        active.remove(a.entity.getUniqueId());
        continue;
      }
      if (a.definition.recurring != null) {
        for (final String id : a.definition.recurring.getKeys(false)) {
          final ConfigurationSection settings = a.definition.recurring.getConfigurationSection(id);
          if (settings == null) continue;
          final EncounterAbility ability = abilities.get(settings.getString("ability", "message"));
          if (ability == null) continue;
          final Map<String, Long> next =
              timers.computeIfAbsent(a.entity.getUniqueId(), k -> new HashMap<>());
          final long interval = Math.max(1, settings.getInt("interval-seconds", 10)) * 1000L;
          if (now < next.computeIfAbsent(id, k -> now + interval)) continue;
          next.put(id, now + interval);
          try {
            ability.execute(p, a.entity, settings);
          } catch (final RuntimeException ex) {
            plugin
                .getLogger()
                .warning(
                    me.unfear.Slayer.Language.message(
                            "ENCOUNTER_DIAGNOSTICS.ABILITY_FAILED", "Ability failed: ")
                        + ex.getMessage());
          }
        }
      }
      final var health = a.entity.getAttribute(attribute("MAX_HEALTH"));
      if (health != null) {
        final double fraction = Math.max(0, Math.min(1, a.entity.getHealth() / health.getValue()));
        a.bar.setProgress(fraction);
        if (a.definition.phases != null) {
          for (final String id : a.definition.phases.getKeys(false)) {
            final ConfigurationSection phase = a.definition.phases.getConfigurationSection(id);
            if (phase == null || fraction > phase.getDouble("health-below", .5)) continue;
            final EncounterAbility ability = abilities.get(phase.getString("ability", "message"));
            if (ability == null
                || !fired.computeIfAbsent(a.entity.getUniqueId(), k -> new HashSet<>()).add(id)) {
              continue;
            }
            try {
              ability.execute(p, a.entity, phase);
            } catch (final RuntimeException ex) {
              plugin
                  .getLogger()
                  .warning(
                      me.unfear.Slayer.Language.message(
                              "ENCOUNTER_DIAGNOSTICS.ABILITY_FAILED", "Ability failed: ")
                          + ex.getMessage());
            }
          }
        }
      }
    }
  }

  public void close() {
    active
        .values()
        .forEach(
            a -> {
              a.bar.removeAll();
              a.entity.remove();
            });
    active.clear();
    new ArrayList<>(sessions.keySet()).forEach(this::release);
    cooldowns.clear();
    fired.clear();
    timers.clear();
    persist();
    writer.close();
    for (final Player p : Bukkit.getOnlinePlayers()) returns.restore(p);
    privateArenas.cleanup();
  }

  private boolean insideActive(final Active a, final Location location) {

    final ArenaProvider.Session session = sessions.get(a.entity.getUniqueId());
    try {
      return session == null ? inside(a.definition, location) : session.contains(location);
    } catch (final RuntimeException ex) {
      return false;
    }
  }

  private boolean inside(final Definition d, final Location l) {

    if (d.arenaWorld.isEmpty()) return true;
    if (l.getWorld() == null || !d.arenaWorld.equals(l.getWorld().getName())) return false;
    final double x = l.getX() - d.arenaX;
    double y = l.getY() - d.arenaY;
    final double z = l.getZ() - d.arenaZ;
    return x * x + y * y + z * z <= d.arenaRadius * d.arenaRadius;
  }

  private void assign(Player p, PlayerData data, String id) {

    final Definition d = definitions.get(id);
    final String path = p.getUniqueId() + ".assignment";
    if (d == null
        || !d.boss
        || d.assignmentKills <= 0
        || records.contains(path)
        || !eligible(d, p, data)
        || !event(p, id, "ASSIGN")) {
      p.sendMessage(
          me.unfear.Slayer.Language.message("ENCOUNTERS.UNAVAILABLE", "&cEncounter unavailable."));
      return;
    }
    records.set(path + ".id", id);
    records.set(path + ".kills", 0);
    records.set(path + ".target", d.assignmentKills);
    records.set(path + ".reward", d.assignmentReward);
    persist();
    p.sendMessage(
        me.unfear.Slayer.Language.message(
            "ENCOUNTERS.BOSS_ASSIGNMENT_START", "&aBoss assignment accepted!"));
  }

  private Map<String, Integer> killRequirements(final ConfigurationSection s) {

    final Map<String, Integer> result = new LinkedHashMap<>();
    final ConfigurationSection section = s.getConfigurationSection("required-encounter-kills");
    if (section != null) {
      for (String id : section.getKeys(false)) {
        final int count = section.getInt(id, -1);
        if (count < 0) throw new IllegalArgumentException("Invalid encounter kill requirement");
        result.put(id, count);
      }
    }
    return Map.copyOf(result);
  }

  public List<String> bossIds() {
    return definitions.values().stream().filter(Definition::boss).map(Definition::id).toList();
  }

  public int kills(final UUID player, final String id) {
    return records.getInt(player + ".kills." + id);
  }

  public String placeholder(final UUID player, final String key) {

    if (!Bukkit.isPrimaryThread()) return null;
    final String path = player + ".assignment";
    if (key.startsWith("encounter_kills_")) return String.valueOf(kills(player, key.substring(16)));
    return switch (key) {
      case "boss_assignment_id" -> records.getString(path + ".id", "");
      case "boss_assignment_kills" -> String.valueOf(records.getInt(path + ".kills"));
      case "boss_assignment_target" -> String.valueOf(records.getInt(path + ".target"));
      case "encounter_cooldown" ->
          String.valueOf(
              Math.max(
                  0,
                  (records.getLong(player + ".cooldown") - System.currentTimeMillis() + 999)
                      / 1000));
      default -> null;
    };
  }

  private String assignmentLine(String path) {

    return me.unfear.Slayer.Language.message("ENCOUNTERS.ASSIGNMENT_LINE", "%id%: %kills%/%target%")
        .replace(
            "%id%",
            records.getString(
                path + ".id", me.unfear.Slayer.Language.message("ENCOUNTERS.NONE", "None")))
        .replace("%kills%", String.valueOf(records.getInt(path + ".kills")))
        .replace("%target%", String.valueOf(records.getInt(path + ".target")));
  }

  private String label(String key, String fallback) {
    return me.unfear.Slayer.Language.message("encounter-menu-" + key, fallback);
  }

  private void openMenu(final Player p, final String mode, final int requested) {

    if (!p.hasPermission("slayer.open")) return;
    final PlayerData data = plugin.getSlayerLoader().getPlayerData(p.getUniqueId());
    final List<Definition> list = new ArrayList<>(definitions.values());
    final int page = Math.max(0, Math.min(requested, Math.max(0, (list.size() - 1) / 45)));
    final Menu menu = new Menu(p, mode, page);
    for (int i = page * 45; i < Math.min(list.size(), page * 45 + 45); i++) {
      final Definition d = list.get(i);
      final List<String> lore = new ArrayList<>();
      lore.add(label("kills", "&7Kills: ") + kills(p.getUniqueId(), d.id));
      if (mode.equals("collection")) {
        final Set<String> materials = new LinkedHashSet<>();
        for (String drop : d.drops) {
          String[] parts = drop.split(":");
          if (parts.length == 3) materials.add(parts[0]);
        }
        for (String material : materials) {
          final int count = records.getInt(p.getUniqueId() + ".loot." + d.id + "." + material);
          lore.add(
              (count > 0 ? ChatColor.GREEN : ChatColor.GRAY)
                  + me.unfear.Slayer.Language.message("ENCOUNTERS.STAT_LINE", "%id%: %count%")
                      .replace("%id%", material)
                      .replace("%count%", String.valueOf(count)));
        }
      } else {
        lore.add(
            eligible(d, p, data) ? label("unlocked", "&aUnlocked") : label("locked", "&cLocked"));
        lore.addAll(plugin.getUnlocks().details("slayer:encounter/" + d.id, data));
        d.requiredKills.forEach(
            (id, count) ->
                lore.add(
                    label("required-kills", "&7Required kills: ")
                        + id
                        + " "
                        + kills(p.getUniqueId(), id)
                        + "/"
                        + count));
        lore.add(label("cost", "&7Summon cost: ") + d.cost);
        lore.add(label("reward", "&7XP / points: ") + d.xp + " / " + d.points);
        lore.add(
            label("cooldown", "&7Cooldown (seconds): ")
                + placeholder(p.getUniqueId(), "encounter_cooldown"));
      }
      menu.item(
          i % 45,
          d.boss ? Material.WITHER_SKELETON_SKULL : Material.ZOMBIE_HEAD,
          d.name,
          lore,
          mode.equals("browse") && d.boss ? () -> openBoss(p, d.id) : null);
    }
    if (page > 0) {
      menu.item(
          45,
          Material.ARROW,
          label("previous", "&ePrevious"),
          List.of(),
          () -> openMenu(p, mode, page - 1));
    }
    menu.item(
        48,
        Material.BOOK,
        label("browse", "Encounters"),
        List.of(),
        () -> openMenu(p, "browse", 0));
    menu.item(
        49,
        Material.CHEST,
        label("collection", "Collection"),
        List.of(),
        () -> openMenu(p, "collection", 0));
    final String path = p.getUniqueId() + ".assignment";
    menu.item(
        50,
        Material.PAPER,
        label("assignment", "&eBoss assignment"),
        List.of(assignmentLine(path)),
        () -> openAbandon(p));
    if ((page + 1) * 45 < list.size()) {
      menu.item(
          53,
          Material.ARROW,
          label("next", "&eNext"),
          List.of(),
          () -> openMenu(p, mode, page + 1));
    }
    p.openInventory(menu.inventory);
  }

  private void openBoss(Player p, String id) {

    final Definition d = definitions.get(id);
    if (d == null || !d.boss) {
      openMenu(p, "browse", 0);
      return;
    }
    final Menu menu = new Menu(p, "browse", 0);
    menu.item(
        20,
        Material.NETHER_STAR,
        label("summon", "&cSummon boss"),
        List.of(d.name, label("cost", "&7Summon cost: ") + d.cost),
        () -> {
          p.closeInventory();
          p.performCommand("slayerencounter " + id);
        });
    menu.item(
        24,
        Material.PAPER,
        label("accept", "&aAccept assignment"),
        List.of(
            label("kills", "&7Kills: ") + d.assignmentKills,
            label("bonus", "&7Bonus: ") + d.assignmentReward),
        () -> {
          p.closeInventory();
          p.performCommand("slayerencounter assign " + id);
        });
    menu.item(
        49, Material.ARROW, label("back", "&eBack"), List.of(), () -> openMenu(p, "browse", 0));
    p.openInventory(menu.inventory);
  }

  private void openAbandon(Player p) {

    final Menu menu = new Menu(p, "browse", 0);
    final String path = p.getUniqueId() + ".assignment";
    final String id = records.getString(path + ".id");
    if (id != null) {
      menu.item(
          22,
          Material.BARRIER,
          label("abandon", "&cConfirm abandonment"),
          List.of(id),
          () -> {
            p.closeInventory();
            if (id.equals(records.getString(path + ".id")))
              p.performCommand("slayerencounter abandon");
          });
    }
    menu.item(
        49, Material.ARROW, label("back", "&eBack"), List.of(), () -> openMenu(p, "browse", 0));
    p.openInventory(menu.inventory);
  }

  @EventHandler
  public void menuClick(InventoryClickEvent event) {

    if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
    event.setCancelled(true);
    if (!(event.getWhoClicked() instanceof Player p)
        || !menu.owner.equals(p.getUniqueId())
        || !p.hasPermission("slayer.open")
        || event.getRawSlot() < 0
        || event.getRawSlot() >= 54
        || !event.isLeftClick()) {
      return;
    }
    final Runnable action = menu.actions.get(event.getRawSlot());
    if (action != null) {
      Bukkit.getScheduler()
          .runTask(
              plugin,
              () -> {
                if (p.isOnline()
                    && p.hasPermission("slayer.open")
                    && p.getOpenInventory().getTopInventory() == menu.inventory) {
                  action.run();
                }
              });
    }
  }

  @EventHandler
  public void menuDrag(InventoryDragEvent event) {

    if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
  }

  @Override
  public boolean onCommand(
      final CommandSender sender, final Command command, final String label, final String[] args) {

    if (args.length > 0 && args[0].equalsIgnoreCase("rewards")) {
      if (!sender.hasPermission("slayer.encounter.recovery")) return true;
      try {
        if (args.length == 1) {
          for (UUID id : journal.ids()) {
            sender.sendMessage(
                me.unfear.Slayer.Language.message(
                        "ENCOUNTER_RECOVERY.ENTRY", "%id% %owner% step=%step% %state%")
                    .replace("%id%", id.toString())
                    .replace("%owner%", readPlan(id).getString("owner"))
                    .replace("%step%", String.valueOf(journal.step(id)))
                    .replace("%state%", journal.state(id)));
          }
        } else if (args.length == 3 && (args[2].equals("retry") || args[2].equals("skip"))) {
          final UUID id = UUID.fromString(args[1]);
          final UUID owner = UUID.fromString(readPlan(id).getString("owner"));
          if (delivering.contains(owner)) return true;
          journal.resolve(id, args[2].equals("skip"));
          final Player online = Bukkit.getPlayer(owner);
          if (online != null) deliver(online, id);
          sender.sendMessage(
              me.unfear.Slayer.Language.message(
                      "ENCOUNTER_RECOVERY.RESOLVED", "&aReward resolution recorded: %id%")
                  .replace("%id%", id.toString()));
        }
      } catch (Exception ex) {
        sender.sendMessage(
            me.unfear.Slayer.Language.message(
                    "ENCOUNTER_RECOVERY.FAILED", "&cReward recovery failed: %error%")
                .replace("%error%", String.valueOf(ex.getMessage())));
      }
      return true;
    }
    if (!(sender instanceof Player p) || !p.hasPermission("slayer.open")) return true;
    final PlayerData data = plugin.getSlayerLoader().getPlayerData(p.getUniqueId());
    if (args.length == 0) {
      openMenu(p, "browse", 0);
      return true;
    }
    if (args[0].equalsIgnoreCase("claim")) {
      try {
        for (UUID id : journal.ids()) {
          if (p.getUniqueId().toString().equals(readPlan(id).getString("owner"))) deliver(p, id);
        }
      } catch (Exception ex) {
        p.sendMessage(
            me.unfear.Slayer.Language.message(
                    "ENCOUNTER_RECOVERY.FAILED", "&cReward recovery failed: %error%")
                .replace("%error%", String.valueOf(ex.getMessage())));
      }
      return true;
    }
    if (args[0].equalsIgnoreCase("menu")) {
      openMenu(p, "browse", 0);
      return true;
    }
    if (args[0].equalsIgnoreCase("log")) {
      openMenu(p, "collection", 0);
      return true;
    }
    if (pending(p.getUniqueId())
        && (args[0].equalsIgnoreCase("assign") || args[0].equalsIgnoreCase("abandon"))) {
      p.sendMessage(
          me.unfear.Slayer.Language.message(
              "ENCOUNTERS.REWARD_PENDING", "&cAn encounter reward is awaiting recovery."));
      return true;
    }
    if (args[0].equalsIgnoreCase("assign") && args.length == 2) {
      assign(p, data, args[1]);
      return true;
    }
    if (args[0].equalsIgnoreCase("assignment")) {
      final String path = p.getUniqueId() + ".assignment";
      p.sendMessage(assignmentLine(path));
      return true;
    }
    if (args[0].equalsIgnoreCase("abandon")) {
      final String path = p.getUniqueId() + ".assignment";
      if (records.contains(path) && event(p, records.getString(path + ".id"), "ABANDON")) {
        records.set(path, null);
        persist();
      }
      return true;
    }
    if (args[0].equalsIgnoreCase("stats")) {
      definitions
          .values()
          .forEach(
              d ->
                  p.sendMessage(
                      me.unfear.Slayer.Language.message("ENCOUNTERS.STAT_LINE", "%id%: %count%")
                          .replace("%id%", d.id)
                          .replace(
                              "%count%",
                              String.valueOf(records.getInt(p.getUniqueId() + ".kills." + d.id)))));
      return true;
    }
    if (args[0].equalsIgnoreCase("collection")) {
      final ConfigurationSection loot = records.getConfigurationSection(p.getUniqueId() + ".loot");
      if (loot != null) {
        for (String key : loot.getKeys(true)) {
          if (loot.isInt(key) || loot.isLong(key)) {
            p.sendMessage(
                me.unfear.Slayer.Language.message("ENCOUNTERS.STAT_LINE", "%id%: %count%")
                    .replace("%id%", key)
                    .replace("%count%", String.valueOf(loot.getLong(key))));
          }
        }
      }
      return true;
    }
    if (args[0].equalsIgnoreCase("resetcooldown")) {
      if (!p.hasPermission("slayer.encounter.recovery")) return true;
      Player target = args.length == 2 ? Bukkit.getPlayerExact(args[1]) : p;
      if (target == null) {
        explain(p, null, "unknown-player");
        return true;
      }
      cooldowns.remove(target.getUniqueId());
      records.set(target.getUniqueId() + ".cooldown", null);
      persist();
      explain(p, null, "reset");
      return true;
    }
    boolean diagnostic = args[0].equalsIgnoreCase("diagnose");
    final Definition d = definitions.get(diagnostic && args.length == 2 ? args[1] : args[0]);
    Location location = p.getLocation().add(p.getLocation().getDirection().setY(0).multiply(3));
    String reason = blocker(d, p, data, location);
    if (reason != null) {
      explain(p, d, reason);
    } else if (diagnostic) {
      explain(p, d, "ready");
    } else if (!spawn(d, p, location)) explain(p, d, "spawn");
    return true;
  }

  private record Definition(
      String id,
      boolean boss,
      String name,
      EntityType type,
      int task,
      double chance,
      double health,
      double damage,
      long xp,
      int points,
      int duration,
      int cooldown,
      List<String> drops,
      UnlockService.Requirement requirement,
      String provider,
      String template,
      ConfigurationSection phases,
      int cost,
      int assignmentKills,
      int assignmentReward,
      String arenaWorld,
      double arenaX,
      double arenaY,
      double arenaZ,
      double arenaRadius,
      ConfigurationSection recurring,
      Map<String, Integer> requiredKills,
      String arenaProvider,
      ConfigurationSection arenaSettings,
      ConfigurationSection milestones) {}

  private record Active(
      Definition definition, UUID owner, LivingEntity entity, long expires, BossBar bar) {}

  private final class Menu implements InventoryHolder {

    final UUID owner;
    final String mode;
    final int page;
    final Map<Integer, Runnable> actions = new HashMap<>();
    final Inventory inventory;

    Menu(Player p, String mode, int page) {

      this.owner = p.getUniqueId();
      this.mode = mode;
      this.page = page;
      inventory =
          Bukkit.createInventory(
              this,
              54,
              label(mode, mode.equals("browse") ? "Slayer Encounters" : "Encounter Collection"));
    }

    @Override
    public Inventory getInventory() {
      return inventory;
    }

    void item(int slot, Material material, String name, List<String> lore, Runnable action) {

      final ItemStack item = new ItemStack(material);
      final ItemMeta meta = item.getItemMeta();
      if (meta != null) {
        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
        meta.setLore(lore);
        item.setItemMeta(meta);
      }
      inventory.setItem(slot, item);
      if (action != null) actions.put(slot, action);
    }
  }
}
