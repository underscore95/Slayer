package me.unfear.Slayer;

import org.bukkit.configuration.ConfigurationSection;

/**
 * Represents the configured experience thresholds used to resolve Slayer levels.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class SlayerExperience {

  private final long[] thresholds;

  public SlayerExperience(final ConfigurationSection config) {

    final int max = config == null ? 99 : config.getInt("max-level", 99);
    if (max < 1 || max > 1000) throw new IllegalArgumentException("max-level must be 1-1000");
    thresholds = new long[max + 1];
    final String mode =
        config == null
            ? "RUNESCAPE"
            : config.getString("mode", "RUNESCAPE").toUpperCase(java.util.Locale.ROOT);
    final double base = config == null ? 100 : config.getDouble("base", 100);
    final double growth = config == null ? 1.1 : config.getDouble("growth", 1.1);
    final double scale = config == null ? 1 : config.getDouble("scale", 1);
    if (!Double.isFinite(scale)
        || scale <= 0
        || !Double.isFinite(base)
        || base <= 0
        || !Double.isFinite(growth)
        || growth < 1) {
      throw new IllegalArgumentException("Invalid experience curve parameters");
    }
    double sum = 0;
    for (int level = 2; level <= max; level++) {
      final int n = level - 1;
      final double value;
      switch (mode) {
        case "RUNESCAPE":
          sum += Math.floor(n + 300 * Math.pow(2, n / 7.0));
          value = Math.floor(sum / 4) * scale;
          break;
        case "LINEAR":
          value = base * n * scale;
          break;
        case "EXPONENTIAL":
          sum += base * Math.pow(growth, n - 1);
          value = sum * scale;
          break;
        case "CUSTOM":
          value = config.getLong("thresholds." + level, -1);
          break;
        default:
          throw new IllegalArgumentException("Unknown experience mode: " + mode);
      }
      if (!Double.isFinite(value)
          || value >= Long.MAX_VALUE
          || (long) value <= thresholds[level - 1]) {
        throw new IllegalArgumentException("Invalid XP threshold at level " + level);
      }
      thresholds[level] = (long) value;
    }
  }

  /**
   * Returns the max level.
   *
   * @return max level
   */
  public int getMaxLevel() {
    return thresholds.length - 1;
  }

  public long getRequiredExperience(final int level) {

    if (level < 1 || level > getMaxLevel()) throw new IllegalArgumentException("Invalid level");
    return thresholds[level];
  }

  public int getLevel(final long experience) {

    int low = 1, high = getMaxLevel();
    while (low < high) {
      final int mid = (low + high + 1) / 2;
      if (thresholds[mid] <= experience) {
        low = mid;
      } else high = mid - 1;
    }
    return low;
  }

  public long getRemainingExperience(final long experience) {

    final int level = getLevel(experience);
    return level == getMaxLevel() ? 0 : thresholds[level + 1] - Math.max(0, experience);
  }
}
