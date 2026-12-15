package me.unfear.Slayer;

import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Notifies listeners of a change to a player's Slayer level.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class LevelChangeEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID player;
  private final int oldLevel, newLevel;

  public LevelChangeEvent(final UUID player, final int oldLevel, final int newLevel) {

    this.player = player;
    this.oldLevel = oldLevel;
    this.newLevel = newLevel;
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
   * Returns the old level.
   *
   * @return old level
   */
  public int getOldLevel() {
    return oldLevel;
  }

  /**
   * Returns the new level.
   *
   * @return new level
   */
  public int getNewLevel() {
    return newLevel;
  }

  public HandlerList getHandlers() {
    return HANDLERS;
  }
}
