package me.unfear.Slayer.arsenal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import me.unfear.Slayer.Main;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Tracks equipment acquisitions and upgrade receipts for the collection log.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
final class ArsenalCollection {

  private final Main plugin;
  private final Path path;
  private final YamlConfiguration records;
  private final ArsenalWriter writer;
  private boolean dirty;

  ArsenalCollection(Main plugin) {

    this.plugin = plugin;
    path = plugin.getDataFolder().toPath().resolve("arsenal-collection.yml");
    writer = new ArsenalWriter(path, plugin.getLogger());
    records = new YamlConfiguration();
    if (Files.exists(path)) {
      try {
        records.load(path.toFile());
      } catch (Exception ex) {
        throw new IllegalStateException("Cannot load Arsenal collection", ex);
      }
    }
  }

  private String key(UUID owner, String id) {
    return owner + "." + id;
  }

  long count(UUID owner, String id) {
    return records.getLong(key(owner, id) + ".count");
  }

  long upgrades(UUID owner, String id) {
    return records.getLong(key(owner, id) + ".upgrades");
  }

  boolean received(UUID transaction) {
    return records.getBoolean("receipts." + transaction);
  }

  void record(UUID owner, String id, boolean upgrade, UUID transaction) throws IOException {

    if (records.getBoolean("receipts." + transaction)) {
      flush();
      return;
    }
    String key = key(owner, id);
    long count = count(owner, id);
    records.set(key + ".count", count == Long.MAX_VALUE ? count : count + 1);
    if (upgrade) {
      long n = upgrades(owner, id);
      records.set(key + ".upgrades", n == Long.MAX_VALUE ? n : n + 1);
    }
    records.set(key + ".last", System.currentTimeMillis());
    records.set("receipts." + transaction, true);
    dirty = true;
    flush();
  }

  void prune(UUID transaction) {
    records.set("receipts." + transaction, null);
    dirty = true;
    writer.submit(records.saveToString());
  }

  void diagnostic(String message) {
    writer.diagnostic(message);
  }

  void pruneOrphans(ArsenalJournal journal) throws Exception {

    final java.util.Set<String> active = new java.util.HashSet<>();
    for (String payload : journal.outstanding()) {
      final YamlConfiguration entry = new YamlConfiguration();
      entry.loadFromString(payload);
      active.add(UUID.fromString(entry.getString("transaction")).toString());
    }
    final var receipts = records.getConfigurationSection("receipts");
    if (receipts == null) return;
    for (String id : new java.util.HashSet<>(receipts.getKeys(false))) {
      if (!active.contains(id)) {
        records.set("receipts." + id, null);
        dirty = true;
      }
    }
    background();
  }

  void background() {
    if (dirty) writer.submit(records.saveToString());
  }

  void close() throws IOException {
    try {
      flush();
    } finally {
      writer.close();
    }
  }

  void flush() throws IOException {

    if (!dirty) return;
    writer.barrier(records.saveToString());
    dirty = false;
  }
}
