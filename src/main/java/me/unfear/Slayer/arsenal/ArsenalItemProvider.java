package me.unfear.Slayer.arsenal;

import org.bukkit.inventory.ItemStack;

/**
 * Trusted integration for custom equipment and components. All calls occur on the server thread.
 */
public interface ArsenalItemProvider {

  ItemStack create(String template, int amount);

  boolean matches(String template, ItemStack item);
}
