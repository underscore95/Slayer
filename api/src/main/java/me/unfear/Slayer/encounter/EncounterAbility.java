package me.unfear.Slayer.encounter;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;

/**
 * Executes a configured combat ability for an encounter owner and entity on the server thread.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public interface EncounterAbility {
  /**
   * Applies the configured ability to the active encounter.
   *
   * @param owner encounter owner
   * @param mob active encounter entity
   * @param settings ability configuration
   */
  void execute(Player owner, LivingEntity mob, ConfigurationSection settings);
}
