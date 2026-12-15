package me.unfear.Slayer.master;

import java.util.Map;
import me.unfear.Slayer.unlock.UnlockService.Requirement;

/**
 * Describes a configured Slayer master, its requirements, and assignment settings.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public record SlayerMaster(
    String id,
    String name,
    Requirement requirement,
    int minimum,
    int maximum,
    double experience,
    double points,
    Map<Integer, Integer> weights) {

  public SlayerMaster {

    if (minimum < 0
        || maximum < minimum
        || maximum == Integer.MAX_VALUE
        || !Double.isFinite(experience)
        || experience < 0
        || !Double.isFinite(points)
        || points < 0) {
      throw new IllegalArgumentException("Invalid master: " + id);
    }
    weights = Map.copyOf(weights);
    if (weights.values().stream().anyMatch(w -> w <= 0)) {
      throw new IllegalArgumentException("Invalid weight: " + id);
    }
  }
}
