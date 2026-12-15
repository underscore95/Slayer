package me.unfear.Slayer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * Tracks milestone reward delivery and recovery state.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class MilestoneDelivery {

  private static final Set<UUID> active = new HashSet<>();

  private MilestoneDelivery() {}

  private static boolean persist(final UUID id) {

    ProgressionStore.mark(id);
    return ProgressionStore.flush(id);
  }

  public static void deliver(final Player p, final PlayerData d) {

    final UUID id = d.getPlayer();
    if (!active.add(id)) return;
    try {
      final ConfigurationSection rewards =
          Main.inst.getConfig().getConfigurationSection("progression.level-rewards");
      if (rewards == null) return;
      final YamlConfiguration y = ProgressionStore.read(id);
      for (final String key : rewards.getKeys(false)) {
        final int level;
        try {
          level = Integer.parseInt(key);
        } catch (final NumberFormatException e) {
          continue;
        }
        if (level < 1 || level > d.getLevel() || y.getIntegerList("claimed").contains(level)) {
          continue;
        }
        final String path = "delivery." + level;
        if (!y.contains(path)) {
          y.set(path + ".points", Math.max(0, rewards.getInt(key + ".points")));
          y.set(path + ".commands", rewards.getStringList(key + ".commands"));
          y.set(path + ".next", 0);
          y.set(path + ".state", "READY");
          if (!persist(id)) {
            y.set(path, null);
            ProgressionStore.mark(id);
            return;
          }
        }
        if (!"READY".equals(y.getString(path + ".state"))) continue;
        final List<String> commands = y.getStringList(path + ".commands");
        int next = y.getInt(path + ".next");
        while (next <= commands.size()) {
          y.set(path + ".state", "IN_FLIGHT");
          if (!persist(id)) {
            y.set(path + ".state", "READY");
            ProgressionStore.mark(id);
            return;
          }
          try {
            if (next == 0) {
              d.setPoints(
                  (int)
                      Math.min(
                          Integer.MAX_VALUE, (long) d.getPoints() + y.getInt(path + ".points")));
              d.save();
            } else if (!Bukkit.dispatchCommand(
                Bukkit.getConsoleSender(),
                commands.get(next - 1).replace("%player%", p.getName()))) {
              throw new IllegalStateException("Command returned false");
            }
          } catch (final RuntimeException e) {
            Main.inst
                .getLogger()
                .warning(
                    "Milestone requires reconciliation: "
                        + id
                        + " level "
                        + level
                        + " step "
                        + next
                        + ": "
                        + e);
            return;
          }
          y.set(path + ".next", ++next);
          y.set(path + ".state", "READY");
          if (!persist(id)) {
            y.set(path + ".state", "IN_FLIGHT");
            ProgressionStore.mark(id);
            return;
          }
        }
        final List<Integer> claimed = y.getIntegerList("claimed");
        claimed.add(level);
        y.set("claimed", claimed);
        y.set(path + ".state", "COMPLETE");
        if (!persist(id)) return;
        p.sendMessage(
            me.unfear.Slayer.Language.message(
                    "PROGRESSION.MILESTONE", "&6Slayer milestone %level% claimed!")
                .replace("%level%", key));
      }
    } finally {
      active.remove(id);
    }
  }

  public static boolean resolve(final UUID id, final int level, final boolean skip) {

    if (active.contains(id)) return false;
    final YamlConfiguration y = ProgressionStore.read(id);
    final String path = "delivery." + level;
    if (!"IN_FLIGHT".equals(y.getString(path + ".state"))) return false;
    if (skip) y.set(path + ".next", y.getInt(path + ".next") + 1);
    y.set(path + ".state", "READY");
    return persist(id);
  }
}
