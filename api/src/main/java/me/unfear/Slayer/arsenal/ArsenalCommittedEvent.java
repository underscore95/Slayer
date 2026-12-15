package me.unfear.Slayer.arsenal;

import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.inventory.ItemStack;

/**
 * Notifies listeners after an Arsenal transaction has committed.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ArsenalCommittedEvent extends Event {
  private static final HandlerList HANDLERS = new HandlerList();
  private final ArsenalTransactionEvent transaction;

  public ArsenalCommittedEvent(ArsenalTransactionEvent transaction) {
    this.transaction = transaction;
  }

  /**
   * Returns the transaction id.
   *
   * @return transaction id
   */
  public UUID getTransactionId() {
    return transaction.getTransactionId();
  }

  /**
   * Returns the player.
   *
   * @return player
   */
  public Player getPlayer() {
    return transaction.getPlayer();
  }

  /**
   * Returns the equipment.
   *
   * @return equipment
   */
  public String getEquipment() {
    return transaction.getEquipment();
  }

  /**
   * Returns the parent.
   *
   * @return parent
   */
  public String getParent() {
    return transaction.getParent();
  }

  public boolean isUpgrade() {
    return transaction.isUpgrade();
  }

  /**
   * Returns the result.
   *
   * @return result
   */
  public ItemStack getResult() {
    return transaction.getResult();
  }

  public HandlerList getHandlers() {
    return HANDLERS;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }
}
