package me.unfear.Slayer;

import java.time.Instant;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Evaluates scheduled progression events.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ProgressionSchedule {

  private ProgressionSchedule() {}

  public static double factor(final ConfigurationSection events, final Instant now) {

    double result = 1;
    if (events == null) return result;
    for (final String id : events.getKeys(false)) {
      final ConfigurationSection e = events.getConfigurationSection(id);
      if (e == null || !e.getBoolean("enabled", true)) continue;
      try {
        final Instant start = Instant.parse(e.getString("start", ""));
        final Instant end = Instant.parse(e.getString("end", ""));
        final double factor = e.getDouble("multiplier", 1);
        if (!now.isBefore(start) && now.isBefore(end) && Double.isFinite(factor) && factor >= 1) {
          result = Math.max(result, factor);
        }
      } catch (final java.time.DateTimeException ignored) {
      }
    }
    return result;
  }
}
