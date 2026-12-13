package me.unfear.Slayer;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

public final class LevelChangeEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID player;
  private final int oldLevel, newLevel;

  public LevelChangeEvent(final UUID player, final int oldLevel, final int newLevel) {

    this.player = player;
    this.oldLevel = oldLevel;
    this.newLevel = newLevel;
  }

  public static HandlerList getHandlerList() { return HANDLERS; }

  public UUID getPlayerId() { return player; }

  public int getOldLevel() { return oldLevel; }

  public int getNewLevel() { return newLevel; }

  public HandlerList getHandlers() { return HANDLERS; }
}
