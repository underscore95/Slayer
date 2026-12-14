package me.unfear.Slayer.encounter;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/**
 * Opens an arena session on the server thread. Providers own instance cleanup.
 */
public interface ArenaProvider {

  Session open(Player player, Location proposed, ConfigurationSection settings);

  interface Session extends AutoCloseable {

    Location spawn();

    boolean contains(Location location);

    @Override
    void close();
  }
}
