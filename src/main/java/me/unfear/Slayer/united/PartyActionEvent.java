package me.unfear.Slayer.united;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.List;
import java.util.UUID;

/**
 * Cancellable pre-action notification; the request may still fail validation.
 */
public final class PartyActionEvent extends Event implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID actor;
  private final String action;
  private final PartyRegistry.Party party;
  private final List<String> arguments;
  private boolean cancelled;

  public PartyActionEvent(UUID actor, String action, PartyRegistry.Party party, List<String> arguments) {

    this.actor = actor;
    this.action = action;
    this.party = party;
    this.arguments = List.copyOf(arguments);
  }

  public static HandlerList getHandlerList() { return HANDLERS; }

  public UUID getActor() { return actor; }

  public String getAction() { return action; }

  public PartyRegistry.Party getParty() { return party; }

  public List<String> getArguments() { return arguments; }

  public boolean isCancelled() { return cancelled; }

  public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }

  public HandlerList getHandlers() { return HANDLERS; }
}
