package me.unfear.Slayer.arsenal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/**
 * One outstanding inventory transaction per player; never automatically replay inventory.
 */
final class ArsenalJournal {

  private final Path directory;

  ArsenalJournal(Path directory) { this.directory = directory; }

  static void write(Path target, String payload) throws IOException {

    Files.createDirectories(target.toAbsolutePath().getParent());
    Path temp = Files.createTempFile(target.toAbsolutePath().getParent(), "arsenal-", ".tmp");
    try {
      Files.writeString(temp, payload);
      try(var channel = java.nio.channels.FileChannel.open(temp, StandardOpenOption.WRITE)) {
        channel.force(true);
      }
      Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } finally { Files.deleteIfExists(temp); }
  }

  private Path path(UUID owner) { return directory.resolve(owner + ".yml"); }

  boolean pending(UUID owner) { return !Files.notExists(path(owner)); }

  void prepare(UUID owner, String payload) throws IOException {

    if(pending(owner)) throw new IOException("Outstanding transaction");
    write(path(owner), payload);
  }

  java.util.List<String> outstanding() throws IOException {

    if(Files.notExists(directory)) return java.util.List.of();
    try(var files = Files.list(directory)) {
      final java.util.List<String> payloads = new java.util.ArrayList<>();
      for(Path file : files.toList()) {
        if(!file.getFileName().toString().endsWith(".yml")) continue;
        payloads.add(Files.readString(file));
      }
      return payloads;
    }
  }

  String read(UUID owner) throws IOException { return Files.readString(path(owner)); }

  void clear(UUID owner) throws IOException { Files.delete(path(owner)); }
}
