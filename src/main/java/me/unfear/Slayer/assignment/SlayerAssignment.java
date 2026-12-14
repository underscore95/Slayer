package me.unfear.Slayer.assignment;

import me.unfear.Slayer.SlayerTask;

import java.util.Objects;
import java.util.UUID;

public record SlayerAssignment(UUID id, long assignedAt, String master, SlayerTask task) {

  public SlayerAssignment {
    Objects.requireNonNull(id);
    Objects.requireNonNull(task);
  }

  public SlayerAssignment withMaster(String master) { return new SlayerAssignment(id, assignedAt, master, task); }

  public SlayerAssignment withTask(SlayerTask task) { return new SlayerAssignment(id, assignedAt, master, task); }
}
