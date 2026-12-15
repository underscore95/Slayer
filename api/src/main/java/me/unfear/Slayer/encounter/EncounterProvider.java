package me.unfear.Slayer.encounter;

import org.bukkit.Location;
import org.bukkit.entity.*;

/**
 * Spawns a living entity for an encounter using the requested location, fallback type, and
 * template. Implementations run on the server thread.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public interface EncounterProvider {
  /**
   * Spawns the encounter entity.
   *
   * @param location requested spawn location
   * @param fallback configured Bukkit entity type
   * @param template provider-specific template identifier
   * @return spawned living entity
   */
  LivingEntity spawn(Location location, EntityType fallback, String template);
}
