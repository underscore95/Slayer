package me.unfear.Slayer.arsenal;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Pre-commit notification; cancellation leaves inventory unchanged by Slayer.
 */
public final class ArsenalTransactionEvent extends Event implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID transactionId;
  private final Player player;
  private final String equipment, parent;
  private final ItemStack result;
  private boolean cancelled;

  public ArsenalTransactionEvent(UUID transactionId, Player player, String equipment, String parent, ItemStack result) {

    this.transactionId = transactionId;
    this.player = player;
    this.equipment = equipment;
    this.parent = parent;
    this.result = result.clone();
  }

  public static HandlerList getHandlerList() { return HANDLERS; }

  public UUID getTransactionId() { return transactionId; }

  public Player getPlayer() { return player; }

  public String getEquipment() { return equipment; }

  public String getParent() { return parent; }

  public boolean isUpgrade() { return parent != null; }

  public ItemStack getResult() { return result.clone(); }

  public boolean isCancelled() { return cancelled; }

  public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }

  public HandlerList getHandlers() { return HANDLERS; }
}
