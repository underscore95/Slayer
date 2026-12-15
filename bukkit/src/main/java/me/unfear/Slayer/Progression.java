package me.unfear.Slayer;

import java.util.UUID;
import org.bukkit.Bukkit;

/**
 * Coordinates experience changes, level resolution, and localized progression messages.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class Progression {

  private Progression() {}

  public static PlayerData data(final UUID id) {

    if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Use the server thread");
    return Main.inst.getSlayerLoader().getPlayerData(id);
  }

  public static SlayerExperience curve() {

    return Main.inst.getSlayerLoader().getExperience();
  }

  public static double progress(final PlayerData d) {

    final int level = d.getLevel();
    if (level == curve().getMaxLevel()) return 100;
    final long start = curve().getRequiredExperience(level);
    return 100.0 * (d.getExperience() - start) / (curve().getRequiredExperience(level + 1) - start);
  }

  public static String message(final String key, final String fallback) {

    return Main.inst.getLanguage().progression(key, fallback);
  }

  public static long boosted(final PlayerData d, final long amount) {

    return ProgressionMath.award(amount, ProgressionExtras.multiplier(d));
  }

  public static boolean change(final PlayerData d, long target, final String source) {

    final long old = d.getExperience();
    final long cap =
        Math.max(0, Main.inst.getConfig().getLong("progression.xp-cap", Long.MAX_VALUE));
    target = Math.min(cap, Math.max(0, target));
    if (target == old) return false;
    final ExperienceChangeEvent event =
        new ExperienceChangeEvent(d.getPlayer(), old, target, source);
    Bukkit.getPluginManager().callEvent(event);
    if (event.isCancelled() || d.getExperience() != old) return false;
    final int previous = d.getLevel();
    d.setExperience(target);
    ProgressionExtras.changed(d, old, source);
    if (!source.startsWith("MONSTER:")
        && !source.equals("GAMEPLAY")
        && !source.equals("TASK_COMPLETION")) {
      d.save();
    }
    final org.bukkit.entity.Player online = Bukkit.getPlayer(d.getPlayer());
    if (online != null && Main.inst.getConfig().getBoolean("progression.auto-milestones", true)) {
      ProgressionExtras.milestones(online, d);
    }
    if (previous != d.getLevel()) {
      Bukkit.getPluginManager()
          .callEvent(new LevelChangeEvent(d.getPlayer(), previous, d.getLevel()));
    }
    return true;
  }

  public static boolean setExperience(final UUID id, final long xp) {
    return change(data(id), xp, "API");
  }

  public static boolean setLevel(final UUID id, final int level) {
    return setExperience(id, curve().getRequiredExperience(level));
  }
}
