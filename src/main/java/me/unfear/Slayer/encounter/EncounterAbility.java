package me.unfear.Slayer.encounter;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * Server-thread combat extension.
 */
public interface EncounterAbility {

  void execute(Player owner, LivingEntity mob, ConfigurationSection settings);
}
