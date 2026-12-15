package me.unfear.Slayer.encounter;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Coordinates persistence of encounter records.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
final class RecordWriter implements AutoCloseable {

  private final Path target;
  private final Logger logger;
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private String pending;
  private boolean running;
  private boolean closed;

  RecordWriter(final Path target, final Logger logger) {

    this.target = target;
    this.logger = logger;
  }

  static void write(final Path target, final String snapshot) throws IOException {

    Files.createDirectories(target.toAbsolutePath().getParent());
    final Path temp =
        Files.createTempFile(target.toAbsolutePath().getParent(), "encounter-", ".tmp");
    try {
      Files.writeString(temp, snapshot);
      try (final var channel = java.nio.channels.FileChannel.open(temp, StandardOpenOption.WRITE)) {
        channel.force(true);
      }
      try {
        Files.move(
            temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (final AtomicMoveNotSupportedException ex) {
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(temp);
    }
  }

  synchronized void submit(final String snapshot) {

    if (closed) throw new IllegalStateException("Writer closed");
    pending = snapshot;
    if (!running) {
      running = true;
      worker.execute(this::drain);
    }
  }

  private void drain() {

    while (true) {
      final String snapshot;
      synchronized (this) {
        snapshot = pending;
        pending = null;
        if (snapshot == null) {
          running = false;
          return;
        }
      }
      try {
        write(target, snapshot);
      } catch (final IOException ex) {
        logger.severe("Encounter save failed: " + ex);
        synchronized (this) {
          if (pending == null) pending = snapshot;
          running = false;
        }
        return;
      }
    }
  }

  /** Barrier queued behind all previous writes; called on the server thread. */
  void flush(final String snapshot) throws IOException {

    synchronized (this) {
      pending = null;
    }
    try {
      worker
          .submit(
              () -> {
                write(target, snapshot);
                return null;
              })
          .get();
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new IOException(ex);
    } catch (final ExecutionException ex) {
      throw new IOException(ex.getCause());
    }
    synchronized (this) {
      pending = null;
    }
  }

  @Override
  public void close() {

    synchronized (this) {
      closed = true;
    }
    worker.shutdown();
    try {
      if (!worker.awaitTermination(30, TimeUnit.SECONDS)) {
        logger.severe("Encounter writer did not stop; pending records may be unsaved");
        return;
      }
      final String snapshot;
      synchronized (this) {
        snapshot = pending;
      }
      if (snapshot != null) write(target, snapshot);
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      logger.severe("Encounter shutdown interrupted");
    } catch (final IOException ex) {
      logger.severe("Final encounter save failed: " + ex);
    }
  }
}
