package me.unfear.Slayer.arsenal;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.WeakHashMap;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.unlock.UnlockService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Manages equipment definitions, crafting, upgrades, combat bonuses, and integration providers.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ArsenalService implements Listener, CommandExecutor {

  private final Map<String, Component> components = new LinkedHashMap<>();
  private final Map<String, String> parents = new HashMap<>();
  private final Map<String, Map<String, Integer>> componentCosts = new HashMap<>();
  private final Map<String, List<Rule>> rules = new HashMap<>();
  private final List<ArmorSet> sets = new ArrayList<>();
  private final Map<Projectile, Shot> shots = new WeakHashMap<>();
  private final Map<String, Owned<ArsenalItemProvider>> providers = new LinkedHashMap<>();
  private final Map<String, Owned<ArsenalModifier>> modifiers = new LinkedHashMap<>();
  private final Map<String, Binding> equipmentBindings = new HashMap<>(),
      componentBindings = new HashMap<>();
  private final Set<UUID> crafting = new HashSet<>();
  private final Main plugin;
  private final ArsenalCollection collection;
  private final ArsenalJournal journal;
  private final ArsenalMenu menu;
  private final NamespacedKey key, componentKey;
  private final Map<String, Definition> definitions = new LinkedHashMap<>();
  private double damageCap = 2, xpCap = 2;
  private String stacking = "additive";
  private boolean closed;
  private boolean preserveUpgrade = true;

  public ArsenalService(final Main plugin) {

    this.plugin = plugin;
    collection = new ArsenalCollection(plugin);
    journal = new ArsenalJournal(plugin.getDataFolder().toPath().resolve("arsenal-transactions"));
    menu = new ArsenalMenu(this);
    key = new NamespacedKey(plugin, "arsenal-id");
    componentKey = new NamespacedKey(plugin, "arsenal-component");
  }

  static String ui(final String key, final String fallback) {
    return me.unfear.Slayer.Language.message("arsenal-ui-" + key, fallback);
  }

  private void checkThread() {

    if (!Bukkit.isPrimaryThread() || closed) {
      throw new IllegalStateException("Arsenal unavailable or off server thread");
    }
  }

  private <T> void register(
      final Map<String, Owned<T>> registry, final Plugin owner, final String id, final T value) {

    checkThread();
    Objects.requireNonNull(owner);
    Objects.requireNonNull(value);
    if (!owner.isEnabled() || id == null || id.equals("bukkit") || !id.matches("[a-z0-9_-]+")) {
      throw new IllegalArgumentException("Invalid integration");
    }
    if (registry.putIfAbsent(id, new Owned<>(owner, value)) != null) {
      throw new IllegalArgumentException("Duplicate integration: " + id);
    }
  }

  public void registerItemProvider(
      final Plugin owner, final String id, final ArsenalItemProvider provider) {
    register(providers, owner, id, provider);
  }

  public void registerModifier(
      final Plugin owner, final String id, final ArsenalModifier modifier) {
    register(modifiers, owner, id, modifier);
  }

  public boolean unregisterItemProvider(final Plugin owner, final String id) {

    checkThread();
    final boolean removed = remove(providers, owner, id);
    if (removed) shots.clear();
    return removed;
  }

  public boolean unregisterModifier(final Plugin owner, final String id) {

    checkThread();
    final boolean removed = remove(modifiers, owner, id);
    if (removed) shots.clear();
    return removed;
  }

  private <T> boolean remove(
      final Map<String, Owned<T>> registry, final Plugin owner, final String id) {

    final Owned<T> entry = registry.get(id);
    return entry != null && entry.owner() == owner && registry.remove(id, entry);
  }

  public Set<String> itemProviders() {

    checkThread();
    return Set.copyOf(providers.keySet());
  }

  public Set<String> modifierProviders() {

    checkThread();
    return Set.copyOf(modifiers.keySet());
  }

  @EventHandler
  public void pluginDisabled(final PluginDisableEvent event) {

    final Plugin owner = event.getPlugin();
    providers.values().removeIf(e -> e.owner() == owner);
    modifiers.values().removeIf(e -> e.owner() == owner);
    shots.clear();
  }

  public void close() {

    menu.close();
    try {
      collection.close();
    } catch (final java.io.IOException ex) {
      diagnostic("save", "Arsenal collection save failed: %detail%", ex.toString());
    }
    providers.clear();
    modifiers.clear();
    shots.clear();
    crafting.clear();
    closed = true;
  }

  private void binding(
      final Map<String, Binding> bindings, final String id, final ConfigurationSection section) {

    final String provider = section.getString("provider", "bukkit");
    if (!provider.equals("bukkit")) {
      final String template = section.getString("template", id);
      if (!provider.matches("[a-z0-9_-]+") || template.isBlank()) {
        throw new IllegalArgumentException("Invalid provider binding");
      }
      bindings.put(id, new Binding(provider, template));
    }
  }

  private ArsenalItemProvider provider(final Binding binding) {

    final Owned<ArsenalItemProvider> entry = providers.get(binding.provider());
    if (entry == null || !entry.owner().isEnabled()) {
      throw new IllegalStateException("Unavailable item provider: " + binding.provider());
    }
    return entry.value();
  }

  private ItemStack provided(final Binding binding, final Material material, final int amount) {

    if (binding == null) return new ItemStack(material, amount);
    final ArsenalItemProvider provider = provider(binding);
    final ItemStack item =
        Objects.requireNonNull(provider.create(binding.template(), amount)).clone();
    if (item.getType() != material
        || item.getAmount() != amount
        || !provider.matches(binding.template(), item.clone())) {
      throw new IllegalStateException("Invalid provider item");
    }
    return item;
  }

  private boolean matches(final Binding binding, final ItemStack item) {

    if (binding == null) return true;
    try {
      return provider(binding).matches(binding.template(), item.clone());
    } catch (final RuntimeException ex) {
      return false;
    }
  }

  private String unlock(final String id) {
    return "slayer:arsenal/" + id;
  }

  public List<String> completionIds(String action) {
    return definitions.keySet().stream()
        .filter(id -> !action.equals("craft") || !parents.containsKey(id))
        .filter(id -> !action.equals("upgrade") || parents.containsKey(id))
        .toList();
  }

  public List<Definition> all() {
    return List.copyOf(definitions.values());
  }

  public void backgroundSave() {

    checkThread();
    collection.background();
  }

  public void reload() {

    final File file = new File(plugin.getDataFolder(), "arsenal.yml");
    if (!file.exists()) plugin.saveResource("arsenal.yml", false);
    checkThread();
    final YamlConfiguration config = new YamlConfiguration();
    try {
      config.load(file);
    } catch (final Exception ex) {
      diagnostic("config", "Arsenal configuration rejected: %detail%", ex.toString());
      return;
    }
    try {
      if (config.contains("schema-version")
          && (!config.isInt("schema-version") || config.getInt("schema-version") != 1)) {
        throw new IllegalArgumentException("schema-version");
      }
      boolean changed = false;
      for (final var entry :
          Map.of(
                  "schema-version",
                  1,
                  "upgrades.preserve-properties",
                  true,
                  "combat.stacking",
                  "additive",
                  "combat.damage-cap",
                  2.0,
                  "combat.xp-cap",
                  2.0)
              .entrySet()) {
        if (!config.contains(entry.getKey())) {
          config.set(entry.getKey(), entry.getValue());
          changed = true;
        }
      }
      if (changed) {
        java.nio.file.Files.copy(
            file.toPath(),
            java.nio.file.Files.createTempFile(
                file.toPath().getParent(), "arsenal-before-migration-", ".yml"),
            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        ArsenalJournal.write(file.toPath(), config.saveToString());
      }
    } catch (final Exception ex) {
      diagnostic("migration", "Arsenal migration rejected: %detail%", ex.toString());
      return;
    }
    collection.diagnostic(
        org.bukkit.ChatColor.stripColor(
            me.unfear.Slayer.Language.message(
                "ARSENAL_DIAGNOSTICS.BACKGROUND", "Arsenal background save failed")));
    if (crafting.isEmpty()) {
      try {
        collection.pruneOrphans(journal);
      } catch (final Exception ex) {
        diagnostic("prune", "Arsenal receipt cleanup skipped: %detail%", ex.toString());
      }
    }
    preserveUpgrade = config.getBoolean("upgrades.preserve-properties", true);
    definitions.keySet().forEach(id -> plugin.getUnlocks().unregister(unlock(id)));
    definitions.clear();
    equipmentBindings.clear();
    componentBindings.clear();
    components.clear();
    parents.clear();
    componentCosts.clear();
    rules.clear();
    sets.clear();
    shots.clear();
    damageCap = ArsenalMath.cap(config.getDouble("combat.damage-cap", 2));
    xpCap = ArsenalMath.cap(config.getDouble("combat.xp-cap", 2));
    stacking = config.getString("combat.stacking", "additive");
    if (!Set.of("additive", "multiplicative", "highest").contains(stacking)) stacking = "additive";
    final ConfigurationSection materials = config.getConfigurationSection("components");
    if (materials != null) {
      for (final String id : materials.getKeys(false)) {
        try {
          final Material m = Material.valueOf(materials.getString(id + ".material", "PAPER"));
          if (!id.matches("[a-z0-9_-]+") || !m.isItem() || m.isAir()) {
            throw new IllegalArgumentException();
          }
          binding(
              componentBindings, id, Objects.requireNonNull(materials.getConfigurationSection(id)));
          components.put(id, new Component(m, materials.getString(id + ".name", id)));
        } catch (final RuntimeException ex) {
          diagnostic("component", "Invalid Arsenal component: %detail%", id);
        }
      }
    }
    final ConfigurationSection root = config.getConfigurationSection("equipment");
    if (root == null) return;
    for (final String id : root.getKeys(false)) {
      try {
        final ConfigurationSection s = root.getConfigurationSection(id);
        if (s == null || !s.getBoolean("enabled", true)) continue;
        final Map<Material, Integer> ingredients = new EnumMap<>(Material.class);
        final ConfigurationSection cost = s.getConfigurationSection("ingredients");
        if (cost != null) {
          for (final String m : cost.getKeys(false)) {
            ingredients.put(Material.valueOf(m), cost.getInt(m));
          }
        }
        final Map<String, Integer> kills = new LinkedHashMap<>();
        final ConfigurationSection req = s.getConfigurationSection("required-encounter-kills");
        if (req != null) for (final String k : req.getKeys(false)) kills.put(k, req.getInt(k, -1));
        final Definition d =
            new Definition(
                id,
                s.getString("name", id),
                Material.valueOf(s.getString("material", "IRON_SWORD")),
                EquipmentSlot.valueOf(s.getString("slot", "HAND")),
                s.getDouble("damage-bonus"),
                s.getDouble("xp-bonus"),
                ingredients,
                UnlockService.Requirement.read(s, 1),
                kills);
        final Map<String, Integer> custom = new LinkedHashMap<>();
        final ConfigurationSection cc = s.getConfigurationSection("components");
        if (cc != null) {
          for (final String c : cc.getKeys(false)) {
            if (!components.containsKey(c) || cc.getInt(c) <= 0) {
              throw new IllegalArgumentException("Invalid component cost: " + c);
            }
            custom.put(c, cc.getInt(c));
          }
        }
        binding(equipmentBindings, id, s);
        final String parent = s.getString("upgrade-from", "");
        if (!parent.isEmpty()) parents.put(id, parent);
        componentCosts.put(id, Map.copyOf(custom));
        plugin
            .getUnlocks()
            .register(
                new UnlockService.Unlock(
                    unlock(id),
                    "EQUIPMENT",
                    d.name(),
                    d.requirement(),
                    (p, data) ->
                        d.encounterKills().entrySet().stream()
                            .allMatch(
                                e ->
                                    plugin.getEncounters().kills(p.getUniqueId(), e.getKey())
                                        >= e.getValue())));
        definitions.put(id, d);
        final List<Rule> effects = new ArrayList<>();
        effects.add(new Rule("assignment", "*", new Effect(d.damage(), d.xp())));
        effects.addAll(readRules(s.getConfigurationSection("modifiers")));
        rules.put(id, List.copyOf(effects));
      } catch (final RuntimeException ex) {
        diagnostic("equipment", "Invalid Arsenal equipment: %detail%", id + ": " + ex.getMessage());
      }
    }
    final ConfigurationSection setRoot = config.getConfigurationSection("armor-sets");
    if (setRoot != null) {
      for (final String id : setRoot.getKeys(false)) {
        try {
          final ConfigurationSection section =
              Objects.requireNonNull(setRoot.getConfigurationSection(id));
          final Set<String> pieces = Set.copyOf(section.getStringList("pieces"));
          final Set<EquipmentSlot> slots = new HashSet<>();
          if (pieces.size() < 2) throw new IllegalArgumentException("Set requires two pieces");
          for (final String piece : pieces) {
            final Definition d = Objects.requireNonNull(definitions.get(piece));
            if (!Set.of(
                        EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS,
                        EquipmentSlot.FEET)
                    .contains(d.slot())
                || !slots.add(d.slot())) {
              throw new IllegalArgumentException("Invalid set slots");
            }
          }
          sets.add(
              new ArmorSet(id, pieces, readRules(section.getConfigurationSection("modifiers"))));
        } catch (final RuntimeException ex) {
          diagnostic("set", "Invalid Arsenal armor set: %detail%", id);
        }
      }
    }
  }

  private List<Rule> readRules(final ConfigurationSection root) {

    final List<Rule> result = new ArrayList<>();
    if (root != null) {
      for (final String scope : root.getKeys(false)) {
        if (!Set.of("assignment", "superior", "boss").contains(scope)) continue;
        final ConfigurationSection group = root.getConfigurationSection(scope);
        if (group == null) continue;
        for (final String target : group.getKeys(false)) {
          final ConfigurationSection entry = group.getConfigurationSection(target);
          if (entry == null) continue;
          final double damage = entry.getDouble("damage"), xp = entry.getDouble("xp");
          if (ArsenalMath.valid(damage) && ArsenalMath.valid(xp)) {
            result.add(new Rule(scope, target, new Effect(damage, xp)));
          } else {
            diagnostic("modifier", "Invalid Arsenal modifier: %detail%", scope + "/" + target);
          }
        }
      }
    }
    return List.copyOf(result);
  }

  public ItemStack createComponent(final String id, final int amount) {

    checkThread();
    final Component c = Objects.requireNonNull(components.get(id), "Unknown component: " + id);
    if (amount < 1 || amount > c.material().getMaxStackSize()) {
      throw new IllegalArgumentException("Invalid component amount");
    }
    final ItemStack item = provided(componentBindings.get(id), c.material(), amount);
    final ItemMeta meta = item.getItemMeta();
    if (!componentBindings.containsKey(id)) {
      meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', c.name()));
    }
    meta.getPersistentDataContainer().set(componentKey, PersistentDataType.STRING, id);
    item.setItemMeta(meta);
    return item;
  }

  public boolean validComponent(final String id, final int amount) {

    checkThread();
    final Component c = components.get(id);
    return c != null
        && amount > 0
        && amount <= c.material().getMaxStackSize()
        && available(componentBindings.get(id));
  }

  private boolean available(final Binding binding) {

    if (binding == null) return true;
    try {
      provider(binding);
      return true;
    } catch (final RuntimeException ex) {
      return false;
    }
  }

  private boolean isComponent(final ItemStack item, final String id) {

    return item != null
        && item.hasItemMeta()
        && components.containsKey(id)
        && item.getType() == components.get(id).material()
        && matches(componentBindings.get(id), item)
        && id.equals(
            item.getItemMeta()
                .getPersistentDataContainer()
                .get(componentKey, PersistentDataType.STRING));
  }

  private PlayerData data(final Player p) {
    return plugin.getSlayerLoader().getPlayerData(p.getUniqueId());
  }

  public boolean allows(final Player p, final Definition d) {
    return plugin.getUnlocks().allows(unlock(d.id()), p, data(p));
  }

  public ItemStack create(final String id) {

    checkThread();
    final Definition d = Objects.requireNonNull(definitions.get(id), "Unknown equipment");
    final ItemStack item = provided(equipmentBindings.get(id), d.material(), 1);
    final ItemMeta meta = item.getItemMeta();
    if (!equipmentBindings.containsKey(id)) {
      meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', d.name()));
    }
    meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
    item.setItemMeta(meta);
    return item;
  }

  public Optional<Definition> identify(final ItemStack item) {

    checkThread();
    if (item == null || !item.hasItemMeta()) return Optional.empty();
    final String id =
        item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    final Definition d = definitions.get(id);
    return d != null && item.getType() == d.material() && matches(equipmentBindings.get(id), item)
        ? Optional.of(d)
        : Optional.empty();
  }

  private List<Rule> equipped(final Player p) {

    final List<Rule> result = new ArrayList<>();
    final Set<String> seen = new HashSet<>();
    for (final EquipmentSlot slot :
        List.of(
            EquipmentSlot.HAND,
            EquipmentSlot.OFF_HAND,
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET)) {
      final Definition d = identify(p.getInventory().getItem(slot)).orElse(null);
      if (d != null && d.slot() == slot && allows(p, d) && seen.add(d.id())) {
        result.addAll(rules.getOrDefault(d.id(), List.of()));
      }
    }
    for (final ArmorSet set : sets) if (seen.containsAll(set.pieces())) result.addAll(set.rules());
    for (final Owned<ArsenalModifier> entry : List.copyOf(modifiers.values())) {
      if (!entry.owner().isEnabled()) continue;
      try {
        final List<ArsenalModifier.Effect> effects = List.copyOf(entry.value().effects(p));
        if (effects.size() > 256) throw new IllegalArgumentException("Too many effects");
        for (final ArsenalModifier.Effect effect : effects) {
          result.add(
              new Rule(effect.scope(), effect.target(), new Effect(effect.damage(), effect.xp())));
        }
      } catch (final RuntimeException ex) {
        diagnostic("callback", "Arsenal modifier failed: %detail%", entry.owner().getName());
      }
    }
    return List.copyOf(result);
  }

  private double bonus(
      final List<Rule> effects, final String scope, final String id, final boolean xp) {

    return ArsenalMath.combine(
        effects.stream()
            .filter(r -> r.matches(scope, id))
            .mapToDouble(r -> xp ? r.effect().xp() : r.effect().damage())
            .toArray(),
        stacking,
        xp ? xpCap : damageCap);
  }

  public long taskXp(final Player p, final long base) {

    checkThread();
    final PlayerData d = data(p);
    return d.getCurrentTask() == null
        ? base
        : ArsenalMath.scale(
            base,
            bonus(
                equipped(p),
                "assignment",
                String.valueOf(d.getCurrentTask().getMobType().getId()),
                true),
            xpCap);
  }

  public long encounterXp(final Player p, final long base, final String id, final boolean boss) {

    checkThread();
    return ArsenalMath.scale(base, bonus(equipped(p), boss ? "boss" : "superior", id, true), xpCap);
  }

  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void launch(final ProjectileLaunchEvent event) {

    if (event.getEntity().getShooter() instanceof final Player p) {
      shots.put(event.getEntity(), new Shot(p.getUniqueId(), equipped(p)));
    }
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void damage(final EntityDamageByEntityEvent event) {

    if (!(event.getEntity() instanceof LivingEntity) || event.getEntity() instanceof Player) return;
    final Player p;
    final List<Rule> effects;
    if (event.getDamager() instanceof final Player player) {
      p = player;
      effects = equipped(p);
    } else if (event.getDamager() instanceof final Projectile projectile
        && projectile.getShooter() instanceof final Player player) {
      p = player;
      final Shot shot = shots.get(projectile);
      if (shot == null || !shot.owner().equals(p.getUniqueId())) return;
      effects = shot.rules();
    } else {
      return;
    }
    final String[] encounter = plugin.getEncounters().combatTarget(p, event.getEntity());
    if (encounter != null) {
      event.setDamage(event.getDamage() * (1 + bonus(effects, encounter[0], encounter[1], false)));
      return;
    }
    if (event
        .getEntity()
        .getPersistentDataContainer()
        .has(new NamespacedKey(plugin, "encounter"), PersistentDataType.STRING)) {
      return;
    }
    final PlayerData data = data(p);
    if (data.getCurrentTask() == null
        || data.completedCurrentTask()
        || !data.getCurrentTask().getMobType().isThis(event.getEntity())) {
      return;
    }
    event.setDamage(
        event.getDamage()
            * (1
                + bonus(
                    effects,
                    "assignment",
                    String.valueOf(data.getCurrentTask().getMobType().getId()),
                    false)));
  }

  public void open(final Player p) {
    menu.open(p, "all", 0);
  }

  public void transact(final Player p, final String id) {
    onCommand(
        p,
        plugin.getCommand("slayerarsenal"),
        "slayerarsenal",
        new String[] {parents.containsKey(id) ? "upgrade" : "craft", id});
  }

  void showDetails(final Player p, final String id) {

    final Definition d = definition(id);
    if (d != null) preview(p, d).forEach(p::sendMessage);
  }

  String parent(final String id) {
    return parents.get(id);
  }

  Definition definition(final String id) {
    return definitions.get(id);
  }

  Set<String> componentIds() {
    return new LinkedHashSet<>(components.keySet());
  }

  Material componentMaterial(final String id) {
    return components.get(id).material();
  }

  String componentName(final String id) {
    return components.get(id).name();
  }

  long acquired(final Player p, final String id) {
    return collection.count(p.getUniqueId(), id);
  }

  long upgraded(final Player p, final String id) {
    return collection.upgrades(p.getUniqueId(), id);
  }

  int discovered(final Player p) {
    return (int) all().stream().filter(d -> acquired(p, d.id()) > 0).count();
  }

  private Set<String> equippedIds(final Player p) {

    final Set<String> ids = new HashSet<>();
    for (final EquipmentSlot slot :
        List.of(
            EquipmentSlot.HAND,
            EquipmentSlot.OFF_HAND,
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET)) {
      identify(p.getInventory().getItem(slot))
          .filter(d -> d.slot() == slot && allows(p, d))
          .ifPresent(d -> ids.add(d.id()));
    }
    return ids;
  }

  private String percent(final double n) {
    return String.format(Locale.ROOT, "%.1f%%", n * 100);
  }

  private String effectLine(final Rule r) {
    return ui("effect", "&7%scope% / %target%: +%damage% damage, +%xp% XP")
        .replace("%scope%", r.scope())
        .replace("%target%", r.target())
        .replace("%damage%", percent(r.effect().damage()))
        .replace("%xp%", percent(r.effect().xp()));
  }

  List<String> preview(final Player p, final Definition d) {

    final List<String> lines = new ArrayList<>();
    lines.add(ui(allows(p, d) ? "unlocked" : "locked", allows(p, d) ? "&aUnlocked" : "&cLocked"));
    lines.addAll(plugin.getUnlocks().details(unlock(d.id()), data(p)));
    d.encounterKills()
        .forEach(
            (id, n) ->
                lines.add(id + ": " + plugin.getEncounters().kills(p.getUniqueId(), id) + "/" + n));
    rules.getOrDefault(d.id(), List.of()).forEach(r -> lines.add(effectLine(r)));
    final ItemStack[] storage = p.getInventory().getStorageContents();
    if (parent(d.id()) != null) {
      lines.add(
          ui("parent", "&7Prerequisite: ")
              + parent(d.id())
              + ": "
              + (Arrays.stream(storage)
                      .anyMatch(
                          i -> identify(i).map(Definition::id).orElse("").equals(parent(d.id())))
                  ? "1/1"
                  : "0/1"));
    }
    d.ingredients()
        .forEach(
            (m, n) ->
                lines.add(
                    m.name()
                        + ": "
                        + Arrays.stream(storage)
                            .filter(i -> i != null && i.getType() == m && !i.hasItemMeta())
                            .mapToLong(ItemStack::getAmount)
                            .sum()
                        + "/"
                        + n));
    componentCosts
        .getOrDefault(d.id(), Map.of())
        .forEach(
            (id, n) ->
                lines.add(
                    id
                        + ": "
                        + Arrays.stream(storage)
                            .filter(i -> isComponent(i, id))
                            .mapToLong(ItemStack::getAmount)
                            .sum()
                        + "/"
                        + n));
    if (!available(equipmentBindings.get(d.id()))) {
      lines.add(ui("provider", "&cItem provider unavailable"));
    }
    return lines;
  }

  List<ArsenalMenu.Entry> setEntries(final Player p) {

    final Set<String> ids = equippedIds(p);
    final List<ArsenalMenu.Entry> entries = new ArrayList<>();
    for (final ArmorSet set : sets) {
      final List<String> lore = new ArrayList<>();
      lore.add(
          ui(
              ids.containsAll(set.pieces()) ? "active" : "inactive",
              ids.containsAll(set.pieces()) ? "&aActive" : "&cInactive"));
      set.pieces().stream().sorted().forEach(id -> lore.add((ids.contains(id) ? "§a" : "§7") + id));
      set.rules().forEach(r -> lore.add(effectLine(r)));
      entries.add(new ArsenalMenu.Entry(Material.IRON_CHESTPLATE, set.id(), lore, null));
    }
    return entries;
  }

  List<ArsenalMenu.Entry> bonusEntries(final Player p) {

    final List<Rule> effects = equipped(p);
    final List<ArsenalMenu.Entry> entries = new ArrayList<>();
    final Set<String> targets = new TreeSet<>();
    effects.forEach(r -> targets.add(r.scope() + "/" + r.target()));
    final PlayerData d = data(p);
    if (d.getCurrentTask() != null) {
      targets.add("assignment/" + d.getCurrentTask().getMobType().getId());
    }
    for (final String target : targets) {
      final String[] parts = target.split("/", 2);
      entries.add(
          new ArsenalMenu.Entry(
              Material.BLAZE_POWDER,
              target,
              List.of(
                  effectLine(
                      new Rule(
                          parts[0],
                          parts[1],
                          new Effect(
                              bonus(effects, parts[0], parts[1], false),
                              bonus(effects, parts[0], parts[1], true))))),
              null));
    }
    return entries;
  }

  public String placeholder(final org.bukkit.OfflinePlayer player, final String param) {

    if (!Bukkit.isPrimaryThread()) return null;
    final Player p = player.getPlayer();
    final UUID id = player.getUniqueId();
    if (param.equals("arsenal_total")) return String.valueOf(definitions.size());
    if (param.equals("arsenal_discovered")) {
      return String.valueOf(all().stream().filter(d -> collection.count(id, d.id()) > 0).count());
    }
    if (param.startsWith("arsenal_acquired_")) {
      return String.valueOf(collection.count(id, param.substring(17)));
    }
    if (param.startsWith("arsenal_upgrades_")) {
      return String.valueOf(collection.upgrades(id, param.substring(17)));
    }
    if (p == null) return null;
    if (param.startsWith("arsenal_equipped_")) {
      try {
        final EquipmentSlot slot =
            EquipmentSlot.valueOf(param.substring(17).toUpperCase(Locale.ROOT));
        return identify(p.getInventory().getItem(slot))
            .filter(d -> d.slot() == slot && allows(p, d))
            .map(Definition::id)
            .orElse("");
      } catch (final IllegalArgumentException ex) {
        return null;
      }
    }
    if (param.equals("arsenal_damage_bonus") || param.equals("arsenal_xp_bonus")) {
      final PlayerData d = data(p);
      return d.getCurrentTask() == null || d.completedCurrentTask()
          ? "0"
          : Double.toString(
              100
                  * bonus(
                      equipped(p),
                      "assignment",
                      String.valueOf(d.getCurrentTask().getMobType().getId()),
                      param.equals("arsenal_xp_bonus")));
    }
    return null;
  }

  @EventHandler
  public void menuClick(final org.bukkit.event.inventory.InventoryClickEvent e) {
    menu.click(e);
  }

  @EventHandler
  public void menuDrag(final org.bukkit.event.inventory.InventoryDragEvent e) {
    menu.drag(e);
  }

  private void diagnostic(final String key, final String fallback, final String detail) {

    plugin
        .getLogger()
        .warning(
            org.bukkit.ChatColor.stripColor(
                    me.unfear.Slayer.Language.message("arsenal-diagnostic-" + key, fallback))
                .replace("%detail%", detail));
  }

  private void tell(final CommandSender p, final String key, final String fallback) {
    p.sendMessage(me.unfear.Slayer.Language.message("arsenal-" + key, fallback));
  }

  @Override
  public boolean onCommand(
      final CommandSender sender, final Command command, final String label, final String[] args) {

    checkThread();
    if (args.length > 0 && args[0].equalsIgnoreCase("recovery")) {
      recover(sender, args);
      return true;
    }
    if (!(sender instanceof final Player p)) {
      tell(sender, "player", "&cPlayers only.");
      return true;
    }
    if (args.length == 0 || (args.length == 1 && args[0].equalsIgnoreCase("menu"))) {
      open(p);
      return true;
    }
    if (args.length == 1
        && Set.of("collection", "sets", "bonuses", "components", "upgrades")
            .contains(args[0].toLowerCase(Locale.ROOT))) {
      menu.open(p, args[0].toLowerCase(Locale.ROOT), 0);
      return true;
    }
    if (args.length != 2) {
      tell(p, "usage", "&7/slayerarsenal info <id> | craft <id> | upgrade <id>");
      return true;
    }
    final Definition d = definitions.get(args[1]);
    if (d == null) {
      tell(p, "unknown", "&cUnknown equipment.");
      return true;
    }
    if (args[0].equalsIgnoreCase("info")) {
      showDetails(p, d.id());
      return true;
    }
    if (!args[0].equalsIgnoreCase("craft") && !args[0].equalsIgnoreCase("upgrade")) {
      tell(p, "usage", "&7/slayerarsenal info <id> | craft <id> | upgrade <id>");
      return true;
    }
    if (!allows(p, d)) {
      tell(p, "locked", "&cLocked");
      return true;
    }
    if (journal.pending(p.getUniqueId())) {
      tell(p, "pending", "&cPending Arsenal transaction. Contact staff.");
      return true;
    }
    if (!crafting.add(p.getUniqueId())) {
      tell(p, "busy", "&cCrafting already in progress.");
      return true;
    }
    try {
      final ItemStack[] storage =
          Arrays.stream(p.getInventory().getStorageContents())
              .map(i -> i == null ? null : i.clone())
              .toArray(ItemStack[]::new);
      final ItemStack[] next =
          Arrays.stream(storage).map(i -> i == null ? null : i.clone()).toArray(ItemStack[]::new);
      final String parent = parents.get(d.id());
      if ((parent == null) == args[0].equalsIgnoreCase("upgrade")) {
        tell(p, "usage", "&7Use craft for base equipment and upgrade for tiers.");
        return true;
      }
      ItemStack previous = null;
      if (parent != null) {
        final Set<String> chain = new HashSet<>();
        String cursor = d.id();
        while (cursor != null) {
          if (!chain.add(cursor) || !definitions.containsKey(cursor)) {
            tell(p, "unknown", "&cInvalid upgrade chain.");
            return true;
          }
          cursor = parents.get(cursor);
        }
        boolean found = false;
        for (int i = 0; i < next.length; i++) {
          if (identify(next[i]).map(Definition::id).orElse("").equals(parent)) {
            previous = next[i].clone();
            next[i] = null;
            found = true;
            break;
          }
        }
        if (!found) {
          tell(p, "missing-parent", "&cMissing prerequisite equipment in inventory.");
          return true;
        }
      }
      for (final var cost : componentCosts.getOrDefault(d.id(), Map.of()).entrySet()) {
        int remaining = cost.getValue();
        for (int i = 0; i < next.length && remaining > 0; i++) {
          if (isComponent(next[i], cost.getKey())) {
            final int take = Math.min(remaining, next[i].getAmount());
            remaining -= take;
            if (take == next[i].getAmount()) {
              next[i] = null;
            } else {
              next[i].setAmount(next[i].getAmount() - take);
            }
          }
        }
        if (remaining > 0) {
          tell(p, "missing-component", "&cMissing Slayer crafting components.");
          return true;
        }
      }
      for (final var cost : d.ingredients().entrySet()) {
        int remaining = cost.getValue();
        for (int i = 0; i < next.length && remaining > 0; i++) {
          final ItemStack item = next[i];
          if (item == null || item.getType() != cost.getKey() || item.hasItemMeta()) continue;
          final int take = Math.min(remaining, item.getAmount());
          remaining -= take;
          if (take == item.getAmount()) {
            next[i] = null;
          } else {
            item.setAmount(item.getAmount() - take);
          }
        }
        if (remaining > 0) {
          tell(p, "ingredients", "&cMissing plain crafting materials.");
          return true;
        }
      }
      for (int i = 0; i < next.length; i++) {
        if (next[i] == null || next[i].getType().isAir()) {
          final ItemStack result = create(d.id());
          if (previous != null && preserveUpgrade) preserve(previous, result);
          next[i] = result;
          final ArsenalTransactionEvent pre =
              new ArsenalTransactionEvent(UUID.randomUUID(), p, d.id(), parent, result);
          Bukkit.getPluginManager().callEvent(pre);
          if (pre.isCancelled()) {
            tell(p, "cancelled", "&cCrafting cancelled.");
            return true;
          }
          if (!p.isOnline()
              || definitions.get(d.id()) != d
              || !allows(p, d)
              || !available(equipmentBindings.get(d.id()))
              || !Arrays.equals(storage, p.getInventory().getStorageContents())) {
            tell(p, "changed", "&cCrafting state changed. Try again.");
            return true;
          }
          final YamlConfiguration pending = new YamlConfiguration();
          pending.set("transaction", pre.getTransactionId().toString());
          pending.set("equipment", d.id());
          pending.set("upgrade", parent != null);
          pending.set("before", Arrays.asList(storage));
          pending.set("after", Arrays.asList(next));
          journal.prepare(p.getUniqueId(), pending.saveToString());
          p.getInventory().setStorageContents(next);
          p.saveData();
          collection.record(p.getUniqueId(), d.id(), parent != null, pre.getTransactionId());
          journal.clear(p.getUniqueId());
          collection.prune(pre.getTransactionId());
          Bukkit.getPluginManager().callEvent(new ArsenalCommittedEvent(pre));
          tell(p, "crafted", "&aEquipment crafted.");
          return true;
        }
      }
      tell(p, "space", "&cFree inventory space first.");
      return true;
    } catch (final RuntimeException | java.io.IOException ex) {
      diagnostic("craft", "Arsenal crafting failed: %detail%", ex.toString());
      tell(p, "failed", "&cCrafting failed. Check your inventory.");
      return true;
    } finally {
      crafting.remove(p.getUniqueId());
    }
  }

  private void preserve(final ItemStack previous, final ItemStack result) {

    final ItemMeta old = previous.getItemMeta(), meta = result.getItemMeta();
    if (old == null || meta == null) return;
    old.getEnchants()
        .forEach(
            (enchant, level) -> {
              if (enchant.canEnchantItem(result)
                  && meta.getEnchantLevel(enchant) < level
                  && !meta.hasConflictingEnchant(enchant)) {
                meta.addEnchant(enchant, level, true);
              }
            });
    if (old instanceof final org.bukkit.inventory.meta.Damageable from
        && meta instanceof final org.bukkit.inventory.meta.Damageable to
        && previous.getType().getMaxDurability() > 0
        && result.getType().getMaxDurability() > 0) {
      to.setDamage(
          Math.min(
              result.getType().getMaxDurability() - 1,
              (int)
                  Math.round(
                      (double) from.getDamage()
                          * result.getType().getMaxDurability()
                          / previous.getType().getMaxDurability())));
    }
    result.setItemMeta(meta);
  }

  private void recover(final CommandSender sender, final String[] args) {

    if (!sender.hasPermission("slayer.arsenal.recovery")) {
      tell(sender, "denied", "&cPermission denied.");
      return;
    }
    if (args.length != 3) {
      tell(
          sender,
          "recovery-usage",
          "&7/slayerarsenal recovery <player UUID> <inspect|commit|discard>");
      return;
    }
    try {
      final UUID owner = UUID.fromString(args[1]);
      if (crafting.contains(owner) || !journal.pending(owner)) {
        tell(sender, "no-pending", "&cNo available pending transaction.");
        return;
      }
      final YamlConfiguration entry = new YamlConfiguration();
      entry.loadFromString(journal.read(owner));
      final UUID transaction = UUID.fromString(entry.getString("transaction"));
      final String equipment = entry.getString("equipment");
      if (equipment == null || !equipment.matches("[a-z0-9_-]+")) {
        throw new IllegalArgumentException("Invalid journal equipment");
      }
      if (args[2].equals("inspect")) {
        sender.sendMessage(
            ui("recovery-record", "&7Pending transaction: ") + transaction + " / " + equipment);
        final Player online = Bukkit.getPlayer(owner);
        if (online != null) {
          final List<?> current = Arrays.asList(online.getInventory().getStorageContents());
          sender.sendMessage(
              ui("recovery-state", "&7Inventory comparison: ")
                  + (current.equals(entry.getList("after"))
                      ? "AFTER"
                      : current.equals(entry.getList("before")) ? "BEFORE" : "DIFFERENT"));
        }
        return;
      }
      if (!Set.of("commit", "discard").contains(args[2])) {
        tell(
            sender,
            "recovery-usage",
            "&7/slayerarsenal recovery <player UUID> <inspect|commit|discard>");
        return;
      }
      if (args[2].equals("commit")) {
        collection.record(owner, equipment, entry.getBoolean("upgrade"), transaction);
      } else if (collection.received(transaction)) {
        tell(sender, "already-recorded", "&cCollection already recorded; use commit.");
        return;
      }
      journal.clear(owner);
      collection.prune(transaction);
      plugin
          .getLogger()
          .info("Arsenal recovery " + args[2] + " " + transaction + " by " + sender.getName());
      tell(sender, "resolved", "&aTransaction resolved.");
    } catch (final Exception ex) {
      diagnostic("recovery", "Arsenal recovery failed: %detail%", ex.toString());
      tell(sender, "failed", "&cRecovery failed.");
    }
  }

  public record Definition(
      String id,
      String name,
      Material material,
      EquipmentSlot slot,
      double damage,
      double xp,
      Map<Material, Integer> ingredients,
      UnlockService.Requirement requirement,
      Map<String, Integer> encounterKills) {

    public Definition {

      if (!id.matches("[a-z0-9_-]+")
          || !material.isItem()
          || material.isAir()
          || material.getMaxStackSize() != 1
          || !Double.isFinite(damage)
          || damage < 0
          || damage > 2
          || !Double.isFinite(xp)
          || xp < 0
          || xp > 2
          || ingredients.isEmpty()
          || ingredients.values().stream().anyMatch(n -> n <= 0)
          || encounterKills.values().stream().anyMatch(n -> n < 0)) {
        throw new IllegalArgumentException("Invalid equipment definition");
      }
      ingredients = Map.copyOf(ingredients);
      encounterKills = Map.copyOf(encounterKills);
    }
  }

  private record Component(Material material, String name) {}

  private record Effect(double damage, double xp) {}

  private record Rule(String scope, String target, Effect effect) {

    boolean matches(final String kind, final String id) {
      return scope.equals(kind) && (target.equals("*") || target.equals(id));
    }
  }

  private record ArmorSet(String id, Set<String> pieces, List<Rule> rules) {}

  private record Shot(UUID owner, List<Rule> rules) {}

  private record Owned<T>(Plugin owner, T value) {}

  private record Binding(String provider, String template) {}
}
