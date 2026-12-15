package me.unfear.Slayer.arsenal;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.logging.Logger;

/**
 * Coordinates background persistence of Arsenal records.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
final class ArsenalWriter implements AutoCloseable {

  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final Path path;
  private final Logger logger;
  private Future<?> pending;
  private volatile String diagnostic = "Arsenal background save failed";

  ArsenalWriter(Path path, Logger logger) {
    this.path = path;
    this.logger = logger;
  }

  void diagnostic(String message) {
    diagnostic = message;
  }

  void submit(String snapshot) {

    if (pending != null && !pending.isDone()) return;
    pending =
        worker.submit(
            () -> {
              try {
                ArsenalJournal.write(path, snapshot);
              } catch (IOException ex) {
                logger.log(java.util.logging.Level.SEVERE, diagnostic, ex);
              }
            });
  }

  void barrier(String snapshot) throws IOException {

    try {
      worker
          .submit(
              () -> {
                ArsenalJournal.write(path, snapshot);
                return null;
              })
          .get();
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new IOException(ex);
    } catch (ExecutionException ex) {
      throw new IOException(ex.getCause());
    }
  }

  public void close() {
    worker.shutdown();
  }
}
