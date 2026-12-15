package me.unfear.Slayer.arsenal;

import java.util.List;
import org.bukkit.entity.Player;

/**
 * Supplies target-specific combat and experience bonus rules for equipment evaluation. Effects are
 * evaluated on the server thread and may be captured at projectile launch.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
@FunctionalInterface
public interface ArsenalModifier {

  /**
   * Supplies bonus rules for the current player.
   *
   * @param player player whose equipment is evaluated
   * @return applicable effects
   */
  List<Effect> effects(Player player);

  /**
   * Defines a target-specific damage and experience bonus.
   *
   * @author creatorfromhell
   * @since 0.7.0
   */
  record Effect(String scope, String target, double damage, double xp) {

    public Effect {

      if (!java.util.Set.of("assignment", "superior", "boss").contains(scope)
          || target == null
          || target.isBlank()
          || !ArsenalMath.valid(damage)
          || !ArsenalMath.valid(xp)) {
        throw new IllegalArgumentException("Invalid effect");
      }
    }
  }
}
