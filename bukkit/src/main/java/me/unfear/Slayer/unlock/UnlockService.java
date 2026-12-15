package me.unfear.Slayer.unlock;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.ShopItem;
import me.unfear.Slayer.SlayerTask;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/**
 * Registers unlock definitions and evaluates player eligibility requirements.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class UnlockService {

  private final Map<String, Unlock> entries = new LinkedHashMap<>();

  public void register(final Unlock unlock) {

    if (entries.putIfAbsent(unlock.id(), unlock) != null) {
      throw new IllegalArgumentException("Duplicate unlock: " + unlock.id());
    }
  }

  public void unregister(final String id) {
    entries.remove(id);
  }

  public List<String> details(final String id, final PlayerData d) {

    final Unlock u = entries.get(id);
    if (u == null) return List.of();
    final Requirement q = u.requirement();
    final java.util.ArrayList<String> lines = new java.util.ArrayList<>();
    lines.add(me.unfear.Slayer.Language.message("PROGRESSION_GUI.LEVEL", "&7Level: ") + q.level());
    lines.add(
        me.unfear.Slayer.Language.message("MASTERS.COMPLETED", "&7Completed tasks: ")
            + q.completed());
    if (!q.permission().isEmpty()) {
      lines.add(
          me.unfear.Slayer.Language.message("UNLOCKS.REQUIREMENT_PERMISSION", "&7Permission: ")
              + q.permission());
    }
    q.reputation()
        .forEach(
            (k, v) ->
                lines.add(
                    me.unfear.Slayer.Language.message(
                            "UNLOCKS.REQUIREMENT_REPUTATION", "&7Reputation: ")
                        + k
                        + " "
                        + d.assignmentProfile.reputation.getOrDefault(k, 0)
                        + "/"
                        + v));
    return lines;
  }

  public List<Unlock> all() {
    return List.copyOf(entries.values());
  }

  public boolean allows(final String id, final Player p, final PlayerData d) {

    final Unlock u = entries.get(id);
    return u != null && u.allows(p, d);
  }

  public void reloadBuiltins() {

    entries.keySet().removeIf(id -> id.startsWith("slayer:"));
    for (final SlayerTask t : Main.inst.getSlayerLoader().getSlayerTasks()) {
      final ConfigurationSection s =
          Main.inst.getConfig().getConfigurationSection("tasks." + t.getId());
      register(
          new Unlock(
              "slayer:task/" + t.getId(),
              "TASK",
              t.getName(),
              Requirement.read(s, t.getRequiredLevel()),
              (p, d) -> true));
    }
    for (final ShopItem item : Main.inst.getSlayerLoader().getShopItems()) {
      final ConfigurationSection s =
          Main.inst.getConfig().getConfigurationSection("shop." + item.id());
      register(
          new Unlock(
              "slayer:shop/" + item.id(),
              "SHOP_ITEM",
              item.name(),
              Requirement.read(s, 1),
              (p, d) ->
                  s == null
                      || ((s.getStringList("required-masters").isEmpty()
                              || s.getStringList("required-masters").stream()
                                  .anyMatch(id -> allows("slayer:master/" + id, p, d)))
                          && (s.getStringList("master-shops").isEmpty()
                              || s.getStringList("master-shops").stream()
                                  .anyMatch(id -> allows("slayer:master/" + id, p, d))))));
    }
  }

  public record Requirement(
      int level, int completed, String permission, Map<String, Integer> reputation) {

    public Requirement(final int level, final int completed, final String permission) {
      this(level, completed, permission, Map.of());
    }

    public Requirement {

      if (level < 1 || completed < 0) throw new IllegalArgumentException("Invalid requirement");
      Objects.requireNonNull(permission);
      reputation = Map.copyOf(reputation);
      if (reputation.values().stream().anyMatch(v -> v < 0)) {
        throw new IllegalArgumentException("Invalid reputation requirement");
      }
    }

    public static Requirement read(final ConfigurationSection s, final int level) {

      if (s == null) return new Requirement(level, 0, "");
      final Map<String, Integer> reputation = new LinkedHashMap<>();
      final ConfigurationSection section = s.getConfigurationSection("required-reputation");
      if (section != null) {
        for (final String key : section.getKeys(false))
          reputation.put(key, section.getInt(key, -1));
      }
      return new Requirement(
          s.getInt("required-level", level),
          s.getInt("required-tasks-completed", 0),
          s.getString("permission", ""),
          reputation);
    }

    public boolean allows(final Player p, final PlayerData d) {

      return (!Main.inst.getConfig().getBoolean("progression.enabled", true)
              || d.getLevel() >= level)
          && reputation.entrySet().stream()
              .allMatch(
                  e -> d.assignmentProfile.reputation.getOrDefault(e.getKey(), 0) >= e.getValue())
          && d.getTasksCompleted() >= completed
          && (permission.isEmpty() || p.hasPermission(permission));
    }
  }

  public record Unlock(
      String id,
      String category,
      String name,
      Requirement requirement,
      BiPredicate<Player, PlayerData> extra) {

    public Unlock {

      Objects.requireNonNull(id);
      Objects.requireNonNull(category);
      Objects.requireNonNull(name);
      Objects.requireNonNull(requirement);
      Objects.requireNonNull(extra);
    }

    public boolean allows(final Player p, final PlayerData d) {
      return requirement.allows(p, d) && extra.test(p, d);
    }
  }
}
