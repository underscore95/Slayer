package me.unfear.Slayer.united;

import java.util.*;
import org.bukkit.event.*;

/**
 * Represents a cancellable party action request before the mutation is applied. Cancellation
 * prevents the requested action; successful validation is not implied by an uncancelled event.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class PartyActionEvent extends Event implements Cancellable {
  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID actor;
  private final String action;
  private final PartyRegistry.Party party;
  private final List<String> arguments;
  private boolean cancelled;

  public PartyActionEvent(
      UUID actor, String action, PartyRegistry.Party party, List<String> arguments) {
    this.actor = actor;
    this.action = action;
    this.party = party;
    this.arguments = List.copyOf(arguments);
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

  /**
   * Returns the party.
   *
   * @return party
   */
  public PartyRegistry.Party getParty() {
    return party;
  }

  /**
   * Returns the arguments.
   *
   * @return arguments
   */
  public List<String> getArguments() {
    return arguments;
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

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }
}
