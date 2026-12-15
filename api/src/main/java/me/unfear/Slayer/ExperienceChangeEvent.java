package me.unfear.Slayer;

import java.util.UUID;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Represents a cancellable proposed change to a player's Slayer experience.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ExperienceChangeEvent extends Event implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID player;
  private final long oldExperience, newExperience;
  private final String source;
  private boolean cancelled;

  public ExperienceChangeEvent(
      final UUID player, final long oldExperience, final long newExperience, final String source) {

    this.player = player;
    this.oldExperience = oldExperience;
    this.newExperience = newExperience;
    this.source = source;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }

  /**
   * Returns the player id.
   *
   * @return player id
   */
  public UUID getPlayerId() {
    return player;
  }

  /**
   * Returns the old experience.
   *
   * @return old experience
   */
  public long getOldExperience() {
    return oldExperience;
  }

  /**
   * Returns the new experience.
   *
   * @return new experience
   */
  public long getNewExperience() {
    return newExperience;
  }

  /**
   * Returns the source.
   *
   * @return source
   */
  public String getSource() {
    return source;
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
