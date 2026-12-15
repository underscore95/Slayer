package me.unfear.Slayer.arsenal;

import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.inventory.ItemStack;

/**
 * Represents a cancellable proposed equipment crafting or upgrade transaction.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ArsenalTransactionEvent extends Event implements Cancellable {
  private static final HandlerList HANDLERS = new HandlerList();
  private final UUID transactionId;
  private final Player player;
  private final String equipment, parent;
  private final ItemStack result;
  private boolean cancelled;

  public ArsenalTransactionEvent(
      UUID transactionId, Player player, String equipment, String parent, ItemStack result) {
    this.transactionId = transactionId;
    this.player = player;
    this.equipment = equipment;
    this.parent = parent;
    this.result = result.clone();
  }

  /**
   * Returns the transaction id.
   *
   * @return transaction id
   */
  public UUID getTransactionId() {
    return transactionId;
  }

  /**
   * Returns the player.
   *
   * @return player
   */
  public Player getPlayer() {
    return player;
  }

  /**
   * Returns the equipment.
   *
   * @return equipment
   */
  public String getEquipment() {
    return equipment;
  }

  /**
   * Returns the parent.
   *
   * @return parent
   */
  public String getParent() {
    return parent;
  }

  public boolean isUpgrade() {
    return parent != null;
  }

  /**
   * Returns the result.
   *
   * @return result
   */
  public ItemStack getResult() {
    return result.clone();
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
