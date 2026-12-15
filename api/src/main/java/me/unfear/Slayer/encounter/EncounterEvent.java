package me.unfear.Slayer.encounter;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Represents a cancellable encounter action associated with a player and encounter identifier.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class EncounterEvent extends Event implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();
  public final Player player;
  public final String encounter, action;
  private boolean cancelled;

  public EncounterEvent(final Player player, final String encounter, final String action) {

    this.player = player;
    this.encounter = encounter;
    this.action = action;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }

  public boolean isCancelled() {
    return cancelled;
  }

  public void setCancelled(final boolean value) {
    cancelled = value;
  }

  public HandlerList getHandlers() {
    return HANDLERS;
  }
}
