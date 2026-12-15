package me.unfear.Slayer.united;

import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Notifies listeners of a party action after processing.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class PartyChangeEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID actor;
  private final String action;

  public PartyChangeEvent(final UUID actor, final String action) {

    this.actor = actor;
    this.action = action;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }

  /**
   * Returns the actor.
   *
   * @return actor
   */
  public UUID getActor() {
    return actor;
  }

  /**
   * Returns the action.
   *
   * @return action
   */
  public String getAction() {
    return action;
  }

  public HandlerList getHandlers() {
    return HANDLERS;
  }
}
