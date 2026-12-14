package me.unfear.Slayer.arsenal;

import org.bukkit.entity.Player;

import java.util.List;

/**
 * Supplies immutable target rules at equipment evaluation or projectile launch.
 */
@FunctionalInterface
public interface ArsenalModifier {

  List<Effect> effects(Player player);

  record Effect(String scope, String target, double damage, double xp) {

    public Effect {

      if(!java.util.Set.of("assignment", "superior", "boss").contains(scope) || target == null || target.isBlank()
         || !ArsenalMath.valid(damage) || !ArsenalMath.valid(xp)) {
        throw new IllegalArgumentException("Invalid effect");
      }
    }
  }
}
