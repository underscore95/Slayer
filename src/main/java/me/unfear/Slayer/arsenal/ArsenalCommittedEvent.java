package me.unfear.Slayer.arsenal;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/**
 * Notification after the inventory mutation succeeds; not a durable transaction receipt.
 */
public final class ArsenalCommittedEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();
  private final ArsenalTransactionEvent transaction;

  public ArsenalCommittedEvent(ArsenalTransactionEvent transaction) { this.transaction = transaction; }

  public static HandlerList getHandlerList() { return HANDLERS; }

  public UUID getTransactionId() { return transaction.getTransactionId(); }

  public Player getPlayer() { return transaction.getPlayer(); }

  public String getEquipment() { return transaction.getEquipment(); }

  public String getParent() { return transaction.getParent(); }

  public boolean isUpgrade() { return transaction.isUpgrade(); }

  public ItemStack getResult() { return transaction.getResult(); }

  public HandlerList getHandlers() { return HANDLERS; }
}
