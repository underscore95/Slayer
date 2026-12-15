package me.unfear.Slayer.assignment;

import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Coordinates assignment modifications and their associated restrictions.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class AssignmentService {

  private static final java.util.Set<java.util.UUID> pending = new java.util.HashSet<>();

  private AssignmentService() {}

  public static int setting(final String key, final int fallback) {

    return Math.max(0, Main.inst.getConfig().getInt("assignments." + key, fallback));
  }

  public static long weight(final PlayerData d, final int id, final int base) {

    if (d.assignmentProfile.blocked.contains(id)) return 0;
    return (long) base
        * (d.assignmentProfile.preferred.contains(id)
            ? Math.min(100, Math.max(1, setting("preference-multiplier", 2)))
            : 1);
  }

  public static boolean before(
      final PlayerData d, final String action, final int task, final String master) {

    if (!pending.add(d.getPlayer())) return false;
    try {
      final AssignmentPreEvent event = new AssignmentPreEvent(d.getPlayer(), action, task, master);
      Bukkit.getPluginManager().callEvent(event);
      return !event.isCancelled();
    } finally {
      pending.remove(d.getPlayer());
    }
  }

  public static void event(
      final PlayerData d, final String action, final int task, final String master) {

    Bukkit.getPluginManager().callEvent(new AssignmentEvent(d.getPlayer(), action, task, master));
  }

  public static boolean cancel(final PlayerData d, final boolean skip) {

    if (d.getCurrentTask() == null || d.completedCurrentTask()) return false;
    if (!skip && !Main.inst.getSlayerLoader().isCancelTask()) return false;
    final int cost = skip ? setting("skip-cost", 30) : 0;
    if (d.getPoints() < cost) return false;
    final int id = d.getCurrentTask().getId();
    final String master = d.getMasterId();
    final var original = d.getAssignment();
    if (!before(d, skip ? "SKIP" : "CANCEL", id, master)
        || d.getAssignment() != original
        || d.completedCurrentTask()
        || d.getPoints() < cost) {
      return false;
    }
    d.setPoints(d.getPoints() - cost);
    if (!skip) d.assignmentProfile.streak = 0;
    d.setCurrentTask(null);
    d.assignmentProfile.extended = false;
    d.save();
    event(d, skip ? "SKIPPED" : "CANCELLED", id, master);
    return true;
  }

  public static boolean claim(final PlayerData d) {

    if (!d.completedCurrentTask()) return false;
    final int id = d.getCurrentTask().getId();
    final String master = d.getMasterId();
    final var original = d.getAssignment();
    if (!before(d, "CLAIM", id, master)
        || d.getAssignment() != original
        || !d.completedCurrentTask()) {
      return false;
    }
    final AssignmentProfile a = d.assignmentProfile;
    a.streak = (int) Math.min(Integer.MAX_VALUE, (long) a.streak + 1);
    a.longest = Math.max(a.longest, a.streak);
    int factor = 1;
    final ConfigurationSection milestones =
        Main.inst.getConfig().getConfigurationSection("assignments.streak-multipliers");
    if (milestones != null) {
      for (final String key : milestones.getKeys(false)) {
        try {
          final int interval = Integer.parseInt(key);
          if (interval > 0 && a.streak % interval == 0) {
            factor = Math.max(factor, milestones.getInt(key));
          }
        } catch (final NumberFormatException ignored) {
        }
      }
    }
    d.setPoints(
        (int)
            Math.min(
                Integer.MAX_VALUE,
                (long) d.getPoints() + (long) Math.max(0, d.getReward()) * factor));
    d.setTasksCompleted((int) Math.min(Integer.MAX_VALUE, (long) d.getTasksCompleted() + 1));
    if (master != null) {
      a.reputation.compute(
          master,
          (k, v) ->
              (int)
                  Math.min(
                      Integer.MAX_VALUE,
                      (long) (v == null ? 0 : v) + setting("reputation-per-task", 10)));
    }
    d.setCurrentTask(null);
    a.extended = false;
    d.save();
    event(d, "CLAIMED", id, master);
    return true;
  }

  public static int slots(final PlayerData d) {

    return Math.min(100, 1 + (d.getLevel() - 1) / Math.max(1, setting("block-slot-levels", 20)));
  }
}
