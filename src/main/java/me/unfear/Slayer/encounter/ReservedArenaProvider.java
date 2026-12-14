package me.unfear.Slayer.encounter;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Reserves prebuilt, non-overlapping arena cells. No world cloning or deletion.
 */
final class ReservedArenaProvider implements ArenaProvider {

  private final Map<UUID, Cell> occupied = new HashMap<>();

  @Override
  public Session open(Player player, Location proposed, ConfigurationSection settings) {

    if(settings == null || occupied.containsKey(player.getUniqueId())) return null;
    final ConfigurationSection cells = settings.getConfigurationSection("cells");
    if(cells == null) return null;
    for(String key : cells.getKeys(false)) {
      final ConfigurationSection s = cells.getConfigurationSection(key);
      if(s == null) continue;
      final World world = Bukkit.getWorld(s.getString("world", ""));
      final double radius = s.getDouble("radius", 24);
      if(world == null || world.getDifficulty() == Difficulty.PEACEFUL || !Double.isFinite(radius) || radius < 5 || radius > 256) {
        continue;
      }
      final Location center = new Location(world, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"));
      final Location spawn = center.clone().add(3, 0, 0);
      if(!Double.isFinite(center.getX()) || !Double.isFinite(center.getY()) || !Double.isFinite(center.getZ())) {
        continue;
      }
      final Cell cell = new Cell(center, radius);
      if(occupied.values().stream().anyMatch(cell::overlaps)) continue;
      if(!safe(center) || !safe(spawn)) continue;
      final Location origin = player.getLocation().clone();
      final UUID id = player.getUniqueId();
      occupied.put(id, cell);
      if(!player.teleport(center)) {
        occupied.remove(id);
        continue;
      }
      return new Session() {
        private boolean closed;

        public Location spawn() { return spawn.clone(); }

        public boolean contains(Location location) { return !closed && cell.contains(location); }

        public void close() {

          if(closed) return;
          closed = true;
          try {
            if(player.isOnline() && !player.isDead() && cell.contains(player.getLocation())) {
              player.teleport(origin);
            }
          } finally { occupied.remove(id, cell); }
        }
      };
    }
    return null;
  }

  private boolean safe(Location l) { return l.getBlock().isPassable() && l.clone().add(0, 1, 0).getBlock().isPassable() && l.clone().subtract(0, 1, 0).getBlock().getType().isSolid(); }

  private record Cell(Location center, double radius) {

    boolean contains(Location l) { return center.getWorld().equals(l.getWorld()) && center.distanceSquared(l) <= radius * radius; }

    boolean overlaps(Cell other) { return center.getWorld().equals(other.center.getWorld()) && center.distanceSquared(other.center) <= (radius + other.radius) * (radius + other.radius); }
  }
}
