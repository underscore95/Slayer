package me.unfear.Slayer.encounter;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fresh disposable flat worlds; only journaled worlds are eligible for deletion.
 */
final class PrivateArenaProvider implements ArenaProvider {

  private final Path registry;
  private final Map<String, UUID> active = new HashMap<>();

  PrivateArenaProvider(Plugin plugin) { registry = plugin.getDataFolder().toPath().resolve("private-arenas"); }

  boolean permits(Player player, World world) {

    if(world == null) return false;
    String name = world.getName();
    return !name.matches("slayer_arena_[0-9a-f]{32}") || player.getUniqueId().equals(active.get(name));
  }

  public Session open(Player p, Location proposed, ConfigurationSection settings) {

    String name = "slayer_arena_" + UUID.randomUUID().toString().replace("-", "");
    try { RecordWriter.write(registry.resolve(name), name); } catch(java.io.IOException e) {
      throw new java.io.UncheckedIOException(e);
    }
    World w = Bukkit.createWorld(new WorldCreator(name).type(WorldType.FLAT).generateStructures(false));
    if(w == null) return null;
    active.put(name, p.getUniqueId());
    try {
      w.setDifficulty(Difficulty.NORMAL);
      w.setGameRule(GameRule.DO_MOB_SPAWNING, false);
      w.setAutoSave(false);
      Location center = w.getSpawnLocation();
      center.setY(w.getHighestBlockYAt(center) + 1);
      center.add(.5, 0, .5);
      Location spawn = center.clone().add(3, 0, 0);
      spawn.setY(w.getHighestBlockYAt(spawn) + 1);
      if(!p.teleport(center)) {
        active.remove(name);
        return null;
      }
      return new Session() {
        public Location spawn() { return spawn.clone(); }

        public boolean contains(Location l) { return active.containsKey(name) && w.equals(l.getWorld()) && center.distanceSquared(l) <= 1024; }

        public void close() { active.remove(name); }
      };
    } catch(RuntimeException e) {
      active.remove(name);
      throw e;
    }
  }

  void cleanup() {

    if(!Files.isDirectory(registry)) return;
    Path returns = registry.resolveSibling("arena-returns");
    if(Files.isDirectory(returns)) {
      try(var pending = Files.list(returns)) { if(pending.findAny().isPresent()) return; } catch(
              java.io.IOException e) { return; }
    }
    try(var entries = Files.list(registry)) {
      for(Path entry : entries.toList()) {
        String name = entry.getFileName().toString();
        if(!name.matches("slayer_arena_[0-9a-f]{32}") || active.containsKey(name) || Files.isSymbolicLink(entry) || !Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS) || !Files.readString(entry).equals(name)) {
          continue;
        }
        World w = Bukkit.getWorld(name);
        if(w != null && (!w.getPlayers().isEmpty() || !Bukkit.unloadWorld(w, false))) continue;
        Path root = Bukkit.getWorldContainer().toPath().toAbsolutePath().normalize();
        Path folder = root.resolve(name);
        if(Files.isSymbolicLink(folder)) continue;
        if(Files.exists(folder)) {
          try(var paths = Files.walk(folder)) {
            for(Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
          }
        }
        Files.delete(entry);
      }
    } catch(Exception e) {
      Bukkit.getLogger().warning(me.unfear.Slayer.Progression.message("encounter-diagnostic-slayer-private-arena-cleanup-deferred", "Slayer private arena cleanup deferred: ") + e);
    }
  }
}
