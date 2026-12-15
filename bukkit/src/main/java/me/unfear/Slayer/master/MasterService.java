package me.unfear.Slayer.master;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.SlayerTask;
import me.unfear.Slayer.unlock.UnlockService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * Loads Slayer masters and coordinates master-specific assignment selection and rewards.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class MasterService {

  private final Map<String, List<ReputationTier>> tiers = new LinkedHashMap<>();
  private final Map<String, SlayerMaster> masters = new LinkedHashMap<>();

  public ReputationTier tier(final String id, final PlayerData d) {

    return ReputationTier.select(
        tiers.getOrDefault(id, List.of()), d.assignmentProfile.reputation.getOrDefault(id, 0));
  }

  public List<SlayerMaster> all() {
    return List.copyOf(masters.values());
  }

  public SlayerMaster get(final String id) {
    return masters.get(id);
  }

  public void reload() {

    final File file = new File(Main.inst.getDataFolder(), "masters.yml");
    if (!file.exists()) Main.inst.saveResource("masters.yml", false);
    final ConfigurationSection root =
        YamlConfiguration.loadConfiguration(file).getConfigurationSection("masters");
    final Map<String, List<ReputationTier>> nextTiers = new LinkedHashMap<>();
    final Map<String, SlayerMaster> next = new LinkedHashMap<>();
    if (root != null) {
      for (final String id : root.getKeys(false)) {
        try {
          final ConfigurationSection s = Objects.requireNonNull(root.getConfigurationSection(id));
          final Map<Integer, Integer> weights = new LinkedHashMap<>();
          final ConfigurationSection pool = s.getConfigurationSection("tasks");
          if (pool != null) {
            for (final String key : pool.getKeys(false)) {
              weights.put(Integer.parseInt(key), pool.getInt(key));
            }
          }
          final List<ReputationTier> levels = new ArrayList<>();
          final ConfigurationSection tierSection = s.getConfigurationSection("reputation-tiers");
          if (tierSection != null) {
            for (final String key : tierSection.getKeys(false)) {
              final ConfigurationSection tier =
                  Objects.requireNonNull(tierSection.getConfigurationSection(key));
              final Map<Integer, Integer> tierWeights = new LinkedHashMap<>();
              final ConfigurationSection tasks = tier.getConfigurationSection("tasks");
              if (tasks != null) {
                for (final String task : tasks.getKeys(false)) {
                  tierWeights.put(Integer.parseInt(task), tasks.getInt(task));
                }
              }
              levels.add(
                  new ReputationTier(
                      Integer.parseInt(key),
                      tier.getString("name", key),
                      tier.getDouble("experience-multiplier", 1),
                      tier.getDouble("points-multiplier", 1),
                      tierWeights));
            }
          }
          nextTiers.put(id, List.copyOf(levels));
          next.put(
              id,
              new SlayerMaster(
                  id,
                  s.getString("name", id),
                  UnlockService.Requirement.read(s, 1),
                  s.getInt("minimum-kills", 0),
                  s.getInt("maximum-kills", 0),
                  s.getDouble("experience-multiplier", 1),
                  s.getDouble("points-multiplier", 1),
                  weights));
        } catch (final RuntimeException e) {
          Main.inst.getLogger().warning("Invalid master " + id + ": " + e.getMessage());
        }
      }
    }
    tiers.clear();
    tiers.putAll(nextTiers);
    masters.clear();
    masters.putAll(next);
    Main.inst.getUnlocks().reloadBuiltins();
    for (final SlayerMaster m : all()) {
      Main.inst
          .getUnlocks()
          .register(
              new UnlockService.Unlock(
                  "slayer:master/" + m.id(), "MASTER", m.name(), m.requirement(), (p, d) -> true));
    }
  }

  public boolean assign(final Player p, final PlayerData d, final String id) {

    if (d.getCurrentTask() != null) {
      p.sendMessage(Main.inst.getLanguage().alreadyHasTask());
      return false;
    }
    final SlayerMaster m = get(id);
    if (m == null || !Main.inst.getUnlocks().allows("slayer:master/" + id, p, d)) {
      p.sendMessage(
          me.unfear.Slayer.Language.message("MASTERS.LOCKED", "&cThis master is unavailable."));
      return false;
    }
    final ReputationTier tier = tier(id, d);
    final Map<Integer, Integer> weights = tier.weights().isEmpty() ? m.weights() : tier.weights();
    final List<SlayerTask> pool = new ArrayList<>();
    long total = 0;
    for (final SlayerTask t : Main.inst.getSlayerLoader().getSlayerTasks()) {
      final long w =
          me.unfear.Slayer.assignment.AssignmentService.weight(
              d, t.getId(), weights.isEmpty() ? 1 : weights.getOrDefault(t.getId(), 0));
      if (w > 0 && Main.inst.getUnlocks().allows("slayer:task/" + t.getId(), p, d)) {
        pool.add(t);
        total += w;
      }
    }
    if (total == 0) {
      p.sendMessage(
          me.unfear.Slayer.Language.message(
              "ASSIGNMENTS.NO_ELIGIBLE_TASKS", "&cNo eligible Slayer tasks are available."));
      return false;
    }
    long roll = ThreadLocalRandom.current().nextLong(total);
    for (final SlayerTask t : pool) {
      roll -=
          me.unfear.Slayer.assignment.AssignmentService.weight(
              d, t.getId(), weights.isEmpty() ? 1 : weights.get(t.getId()));
      if (roll >= 0) continue;
      final int quantity =
          m.minimum() == 0
              ? t.getKills()
              : ThreadLocalRandom.current().nextInt(m.minimum(), m.maximum() + 1);
      final SlayerTask snapshot =
          new SlayerTask(
              t.getId(),
              t.getMobType(),
              quantity,
              t.getName(),
              new ArrayList<>(t.getDescription()),
              (int)
                  Math.min(
                      Integer.MAX_VALUE, Math.round(t.getReward() * m.points() * tier.points())));
      snapshot.configureExperience(
          t.getRequiredLevel(),
          Math.round(t.getExperiencePerKill() * m.experience() * tier.experience()),
          Math.round(t.getCompletionExperience() * m.experience() * tier.experience()));
      if (!me.unfear.Slayer.assignment.AssignmentService.before(
          d, "ASSIGN", snapshot.getId(), id)) {
        return false;
      }
      if (d.getCurrentTask() != null) return false;
      d.setCurrentTask(snapshot);
      d.setMasterId(id);
      d.assignmentProfile.extended = false;
      d.save();
      p.sendMessage(Main.inst.getLanguage().slayerTask(quantity, t.getMobType().getName()));
      me.unfear.Slayer.assignment.AssignmentService.event(d, "ASSIGNED", snapshot.getId(), id);
      return true;
    }
    return false;
  }
}
