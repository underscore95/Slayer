package me.unfear.Slayer.encounter;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * Records pending encounter rewards for recovery.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
final class RewardJournal {
  private final Path directory;

  RewardJournal(Path directory) {
    this.directory = directory;
  }

  private Path file(UUID id) {
    return directory.resolve(id + ".txn");
  }

  private record Entry(int step, String state, String payload) {}

  private Entry read(UUID id) throws IOException {
    String[] parts = Files.readString(file(id)).split("\n", 3);
    if (parts.length != 3 || !(parts[1].equals("READY") || parts[1].equals("IN_FLIGHT")))
      throw new IOException("Invalid journal entry: " + id);
    int step = Integer.parseInt(parts[0]);
    if (step < 0) throw new IOException("Invalid cursor");
    return new Entry(step, parts[1], parts[2]);
  }

  private void write(UUID id, Entry e) throws IOException {
    RecordWriter.write(file(id), e.step + "\n" + e.state + "\n" + e.payload);
  }

  void create(UUID id, String payload) throws IOException {
    if (Files.exists(file(id))) throw new IOException("Duplicate transaction");
    write(id, new Entry(0, "READY", payload));
  }

  String payload(UUID id) throws IOException {
    return read(id).payload;
  }

  int step(UUID id) throws IOException {
    return read(id).step;
  }

  String state(UUID id) throws IOException {
    return read(id).state;
  }

  boolean begin(UUID id) throws IOException {
    Entry e = read(id);
    if (!e.state.equals("READY")) return false;
    write(id, new Entry(e.step, "IN_FLIGHT", e.payload));
    return true;
  }

  void advance(UUID id) throws IOException {
    Entry e = read(id);
    if (!e.state.equals("IN_FLIGHT")) throw new IOException("Not in flight");
    write(id, new Entry(Math.addExact(e.step, 1), "READY", e.payload));
  }

  void resolve(UUID id, boolean skip) throws IOException {
    Entry e = read(id);
    if (!e.state.equals("IN_FLIGHT")) throw new IOException("Not in flight");
    write(id, new Entry(skip ? Math.addExact(e.step, 1) : e.step, "READY", e.payload));
  }

  List<UUID> ids() throws IOException {
    if (!Files.exists(directory)) return List.of();
    try (Stream<Path> paths = Files.list(directory)) {
      return paths
          .filter(p -> p.getFileName().toString().endsWith(".txn"))
          .map(p -> UUID.fromString(p.getFileName().toString().replace(".txn", "")))
          .toList();
    }
  }

  void remove(UUID id) throws IOException {
    Files.delete(file(id));
  }
}
