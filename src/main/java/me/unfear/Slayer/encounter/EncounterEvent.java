package me.unfear.Slayer.encounter;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class EncounterEvent extends Event implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();
  public final Player player;
  public final String encounter, action;
  private boolean cancelled;

  public EncounterEvent(Player player, String encounter, String action) {
    this.player = player;
    this.encounter = encounter;
    this.action = action;
  }

  public static HandlerList getHandlerList() { return HANDLERS; }

  public boolean isCancelled() { return cancelled; }

  public void setCancelled(boolean value) { cancelled = value; }

  public HandlerList getHandlers() { return HANDLERS; }
}
