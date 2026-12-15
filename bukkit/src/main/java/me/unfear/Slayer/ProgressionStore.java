package me.unfear.Slayer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Stores supplementary progression records and manages their persistence.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ProgressionStore {

  private static final Map<UUID, YamlConfiguration> cache = new LinkedHashMap<>(16, .75f, true);
  private static final Set<UUID> dirty = new HashSet<>();
  private static final Map<UUID, Future<Boolean>> pending = new HashMap<>();
  private static final ExecutorService writer = Executors.newSingleThreadExecutor();

  private ProgressionStore() {}

  private static File file(final UUID id) {
    return new File(new File(Main.inst.getDataFolder(), "progression"), id + ".yml");
  }

  public static YamlConfiguration read(final UUID id) {

    if (!cache.containsKey(id)) {
      reap();
      evict();
      cache.put(id, YamlConfiguration.loadConfiguration(file(id)));
    }
    return cache.get(id);
  }

  public static void mark(final UUID id) {
    dirty.add(id);
  }

  private static boolean write(final Path target, final String snapshot) {

    Path temp = null;
    try {
      Files.createDirectories(target.getParent());
      temp = Files.createTempFile(target.getParent(), "slayer-", ".tmp");
      try (final FileOutputStream out = new FileOutputStream(temp.toFile())) {
        out.write(snapshot.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        out.getFD().sync();
      }
      try {
        Files.move(
            temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (final AtomicMoveNotSupportedException e) {
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
      }
      return true;
    } catch (final IOException e) {
      java.util.logging.Logger.getLogger("Slayer")
          .log(java.util.logging.Level.SEVERE, "Save failed: " + target, e);
      return false;
    } finally {
      if (temp != null)
        try {
          Files.deleteIfExists(temp);
        } catch (final IOException ignored) {
        }
    }
  }

  private static boolean finish(final UUID id) {

    final Future<Boolean> f = pending.get(id);
    if (f == null) return true;
    try {
      final boolean ok = f.get();
      pending.remove(id);
      if (!ok) dirty.add(id);
      return ok;
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    } catch (final ExecutionException e) {
      pending.remove(id);
      dirty.add(id);
      return false;
    }
  }

  private static void reap() {

    for (final UUID id : new ArrayList<>(pending.keySet())) {
      if (pending.get(id).isDone()) finish(id);
    }
  }

  private static void evict() {

    final int limit = Math.max(1, Main.inst.getConfig().getInt("progression.cache-limit", 512));
    final Iterator<UUID> it = cache.keySet().iterator();
    while (cache.size() >= limit && it.hasNext()) {
      final UUID id = it.next();
      if (!dirty.contains(id) && !pending.containsKey(id)) it.remove();
    }
  }

  /** Durability barrier for reward journal and administrative changes. */
  public static boolean flush(final UUID id) {

    finish(id);
    if (pending.containsKey(id)) return false;
    if (!dirty.contains(id)) return true;
    final boolean ok = write(file(id).toPath(), cache.get(id).saveToString());
    if (ok) dirty.remove(id);
    return ok;
  }

  public static void flushAll() {

    reap();
    final int limit = Math.max(1, Main.inst.getConfig().getInt("progression.write-batch", 64));
    for (final UUID id : new ArrayList<>(dirty)) {
      if (pending.size() >= limit) break;
      if (pending.containsKey(id)) continue;
      final Path path = file(id).toPath();
      final String snapshot = cache.get(id).saveToString();
      pending.put(id, writer.submit(() -> write(path, snapshot)));
      dirty.remove(id);
    }
    evict();
  }

  public static void close() {

    for (final UUID id : new ArrayList<>(pending.keySet())) finish(id);
    for (final UUID id : new ArrayList<>(dirty)) {
      if (!flush(id)) Main.inst.getLogger().severe("Unsaved progression: " + id);
    }
    writer.shutdown();
  }
}
