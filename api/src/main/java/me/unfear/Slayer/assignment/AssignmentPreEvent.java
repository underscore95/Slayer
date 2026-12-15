package me.unfear.Slayer.assignment;

import java.util.UUID;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Represents a cancellable request to change a player's assignment.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class AssignmentPreEvent extends Event implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();
  public final UUID player;
  public final String action, master;
  public final int task;
  private boolean cancelled;

  public AssignmentPreEvent(UUID player, String action, int task, String master) {

    this.player = player;
    this.action = action;
    this.task = task;
    this.master = master;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }

  public boolean isCancelled() {
    return cancelled;
  }

  public void setCancelled(boolean cancelled) {
    this.cancelled = cancelled;
  }

  public HandlerList getHandlers() {
    return HANDLERS;
  }
}
