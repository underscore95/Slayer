package me.unfear.Slayer.arsenal;

/**
 * Validates, combines, caps, and applies Arsenal bonus values.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ArsenalMath {
  private ArsenalMath() {}

  public static boolean valid(double n) {
    return Double.isFinite(n) && n >= 0 && n <= 10;
  }

  public static double cap(double n) {
    return valid(n) ? n : 2;
  }

  public static double combine(double[] values, String mode, double cap) {
    double total = 0;
    for (double n : values) {
      if (!valid(n)) throw new IllegalArgumentException("Invalid bonus");
      total =
          switch (mode) {
            case "highest" -> Math.max(total, n);
            case "multiplicative" -> (1 + total) * (1 + n) - 1;
            default -> total + n;
          };
      total = Math.min(cap(cap), total);
    }
    return total;
  }

  public static long scale(long base, double bonus) {
    return scale(base, bonus, 2);
  }

  public static long scale(long base, double bonus, double cap) {
    if (base <= 0) return 0;
    if (!Double.isFinite(bonus) || bonus < 0) throw new IllegalArgumentException("Invalid bonus");
    return Math.round(base * (1 + Math.min(cap(cap), bonus)));
  }
}
