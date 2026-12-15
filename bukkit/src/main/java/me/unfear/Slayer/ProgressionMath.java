package me.unfear.Slayer;

/**
 * Provides numerical helpers for experience progression.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ProgressionMath {

  private ProgressionMath() {}

  public static double factor(final double value) {
    return Double.isFinite(value) && value >= 0 ? value : 1;
  }

  public static double stack(final String mode, final double... factors) {

    double result = 1;
    for (final double raw : factors) {
      final double f = factor(raw);
      switch (mode) {
        case "ADDITIVE":
          result += f - 1;
          break;
        case "HIGHEST":
          result = Math.max(result, f);
          break;
        default:
          result *= f;
      }
    }
    return Math.max(0, result);
  }

  public static long award(final long amount, final double multiplier) {

    if (amount <= 0 || multiplier <= 0) return 0;
    return Math.round(amount * multiplier);
  }
}
