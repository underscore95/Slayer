package me.unfear.Slayer.master;

import java.util.List;
import java.util.Map;

public record ReputationTier(int threshold, String name, double experience, double points,
                             Map<Integer, Integer> weights) {

  public ReputationTier {

    if(threshold < 0 || !Double.isFinite(experience) || experience < 0 || !Double.isFinite(points) || points < 0) {
      throw new IllegalArgumentException("Invalid reputation tier");
    }
    weights = Map.copyOf(weights);
    if(weights.values().stream().anyMatch(w->w <= 0)) {
      throw new IllegalArgumentException("Invalid tier weight");
    }
  }

  public static ReputationTier select(final List<ReputationTier> tiers, final int reputation) {

    return tiers.stream().filter(t->t.threshold() <= reputation).max(java.util.Comparator.comparingInt(ReputationTier::threshold)).orElse(new ReputationTier(0, "Neutral", 1, 1, Map.of()));
  }
}
