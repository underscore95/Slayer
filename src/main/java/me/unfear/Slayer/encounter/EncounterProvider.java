package me.unfear.Slayer.encounter;

import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;

/**
 * Called on the server thread. Return a newly spawned living entity.
 */
public interface EncounterProvider {

  LivingEntity spawn(Location location, EntityType fallback, String template);
}
