package me.unfear.Slayer.assignment;

import java.util.Objects;
import java.util.UUID;
import me.unfear.Slayer.SlayerTask;

/**
 * Associates a task with its assignment identity, creation time, and master.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public record SlayerAssignment(UUID id, long assignedAt, String master, SlayerTask task) {

  public SlayerAssignment {
    Objects.requireNonNull(id);
    Objects.requireNonNull(task);
  }

  public SlayerAssignment withMaster(String master) {
    return new SlayerAssignment(id, assignedAt, master, task);
  }

  public SlayerAssignment withTask(SlayerTask task) {
    return new SlayerAssignment(id, assignedAt, master, task);
  }
}
