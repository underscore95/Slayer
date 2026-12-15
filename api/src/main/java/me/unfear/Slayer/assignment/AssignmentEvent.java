package me.unfear.Slayer.assignment;

import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Notifies listeners of an assignment action.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class AssignmentEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();
  public final UUID player;
  public final String action, master;
  public final int task;

  public AssignmentEvent(
      final UUID player, final String action, final int task, final String master) {

    this.player = player;
    this.action = action;
    this.task = task;
    this.master = master;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }

  public HandlerList getHandlers() {
    return HANDLERS;
  }
}
