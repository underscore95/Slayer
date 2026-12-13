package me.unfear.Slayer;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

public final class ExperienceChangeEvent extends Event implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID player;
  private final long oldExperience, newExperience;
  private final String source;
  private boolean cancelled;

  public ExperienceChangeEvent(final UUID player, final long oldExperience, final long newExperience, final String source) {

    this.player = player;
    this.oldExperience = oldExperience;
    this.newExperience = newExperience;
    this.source = source;
  }

  public static HandlerList getHandlerList() { return HANDLERS; }

  public UUID getPlayerId() { return player; }

  public long getOldExperience() { return oldExperience; }

  public long getNewExperience() { return newExperience; }

  public String getSource() { return source; }

  public boolean isCancelled() { return cancelled; }

  public void setCancelled(final boolean value) { cancelled = value; }

  public HandlerList getHandlers() { return HANDLERS; }
}
