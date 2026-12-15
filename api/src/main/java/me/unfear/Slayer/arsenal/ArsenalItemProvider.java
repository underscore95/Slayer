package me.unfear.Slayer.arsenal;

import org.bukkit.inventory.ItemStack;

/**
 * Creates and identifies custom equipment and components. Implementations are trusted integrations
 * called on the server thread.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public interface ArsenalItemProvider {

  /**
   * Creates an item using the provider template.
   *
   * @param template provider-specific item identifier
   * @param amount requested stack size
   * @return created item
   */
  ItemStack create(String template, int amount);

  /**
   * Checks whether an item matches the provider template.
   *
   * @param template provider-specific item identifier
   * @param item candidate item
   * @return whether the item matches
   */
  boolean matches(String template, ItemStack item);
}
