package me.unfear.Slayer.encounter;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/**
 * Creates and manages temporary arena reservations for player encounters.
 *
 * <p>An arena provider is responsible for locating, preparing, reserving, and releasing an isolated
 * play area suitable for a single encounter session. Implementations may use prebuilt arena cells,
 * world regions, generated areas, cloned worlds, or any other provider-specific backing strategy.
 *
 * <p>A successful reservation is represented by an {@link ArenaProvider.Session}. The caller is
 * responsible for closing the returned session when the encounter ends so that any reserved
 * resources, player return handling, or cleanup work can be completed.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public interface ArenaProvider {
  /**
   * Reserves an arena for the player.
   *
   * @param player encounter owner
   * @param proposed proposed spawn location
   * @param settings provider-specific configuration
   * @return reserved session, or null if no arena can be reserved
   */
  Session open(Player player, Location proposed, ConfigurationSection settings);

  /**
   * Represents a reserved arena and its cleanup lifecycle.
   *
   * @author creatorfromhell
   * @since 0.7.0
   */
  interface Session extends AutoCloseable {

    /**
     * Returns the spawn location for this reservation.
     *
     * @return encounter spawn location
     */
    Location spawn();

    /**
     * Tests whether a location belongs to this reservation.
     *
     * @param location location to test
     * @return whether the location is inside the arena
     */
    boolean contains(Location location);

    /** Releases the reservation and performs provider-specific cleanup. */
    @Override
    void close();
  }
}
