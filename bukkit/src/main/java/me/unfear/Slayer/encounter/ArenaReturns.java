package me.unfear.Slayer.encounter;

import java.nio.file.*;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Tracks player return locations for encounter arena recovery.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
final class ArenaReturns {
  private final Path directory;

  ArenaReturns(Plugin plugin) {
    directory = plugin.getDataFolder().toPath().resolve("arena-returns");
  }

  private Path file(Player p) {
    return directory.resolve(p.getUniqueId() + ".yml");
  }

  boolean pending(Player p) {
    return Files.exists(file(p));
  }

  void capture(Player p) {
    if (pending(p)) throw new IllegalStateException("Pending arena return");
    Location l = p.getLocation();
    YamlConfiguration y = new YamlConfiguration();
    y.set("world", l.getWorld().getName());
    y.set("x", l.getX());
    y.set("y", l.getY());
    y.set("z", l.getZ());
    y.set("yaw", l.getYaw());
    y.set("pitch", l.getPitch());
    try {
      RecordWriter.write(file(p), y.saveToString());
    } catch (java.io.IOException e) {
      throw new java.io.UncheckedIOException(e);
    }
  }

  Location destination(Player p) throws Exception {
    if (!pending(p)) return null;
    YamlConfiguration y = new YamlConfiguration();
    y.load(file(p).toFile());
    World w = Bukkit.getWorld(y.getString("world", ""));
    if (w == null) return null;
    return new Location(
        w,
        y.getDouble("x"),
        y.getDouble("y"),
        y.getDouble("z"),
        (float) y.getDouble("yaw"),
        (float) y.getDouble("pitch"));
  }

  void restore(Player p) {
    if (!pending(p) || !p.isOnline() || p.isDead()) return;
    try {
      Location l = destination(p);
      if (l == null) return;
      if (p.teleport(l)) {
        p.saveData();
        Files.delete(file(p));
      }
    } catch (Exception e) {
      Bukkit.getLogger()
          .warning(
              me.unfear.Slayer.Progression.message(
                      "encounter-diagnostic-slayer-arena-return-pending",
                      "Slayer arena return pending: ")
                  + p.getUniqueId()
                  + ": "
                  + e);
    }
  }
}
