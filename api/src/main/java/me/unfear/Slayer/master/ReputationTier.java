package me.unfear.Slayer.master;

import java.util.List;
import java.util.Map;

/**
 * Defines a reputation threshold, reward multipliers, and task weight overrides.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public record ReputationTier(
    int threshold, String name, double experience, double points, Map<Integer, Integer> weights) {

  public ReputationTier {

    if (threshold < 0
        || !Double.isFinite(experience)
        || experience < 0
        || !Double.isFinite(points)
        || points < 0) {
      throw new IllegalArgumentException("Invalid reputation tier");
    }
    weights = Map.copyOf(weights);
    if (weights.values().stream().anyMatch(w -> w <= 0)) {
      throw new IllegalArgumentException("Invalid tier weight");
    }
  }

  /**
   * Selects the highest reputation threshold the player satisfies.
   *
   * @param tiers configured tiers
   * @param reputation player reputation
   * @return matching tier, or the neutral default
   */
  public static ReputationTier select(final List<ReputationTier> tiers, final int reputation) {

    return tiers.stream()
        .filter(t -> t.threshold() <= reputation)
        .max(java.util.Comparator.comparingInt(ReputationTier::threshold))
        .orElse(new ReputationTier(0, "Neutral", 1, 1, Map.of()));
  }
}
