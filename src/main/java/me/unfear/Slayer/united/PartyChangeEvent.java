package me.unfear.Slayer.united;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

public final class PartyChangeEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID actor;
  private final String action;

  public PartyChangeEvent(UUID actor, String action) {
    this.actor = actor;
    this.action = action;
  }

  public static HandlerList getHandlerList() { return HANDLERS; }

  public UUID getActor() { return actor; }

  public String getAction() { return action; }

  public HandlerList getHandlers() { return HANDLERS; }
}
