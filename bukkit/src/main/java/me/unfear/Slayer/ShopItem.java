package me.unfear.Slayer;

import java.util.ArrayList;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Describes a purchasable Slayer shop reward and its configured restrictions.
 *
 * @author creatorfromhell
 */
public record ShopItem(
    int id,
    String name,
    ArrayList<String> description,
    int cost,
    ArrayList<String> commands,
    Material material,
    int itemAmount,
    int purchases)
    implements Comparable<ShopItem> {

  public ShopItem(
      final int id,
      final String name,
      final ArrayList<String> description,
      final int cost,
      final ArrayList<String> commands,
      final Material material,
      final int itemAmount,
      final int purchases) {

    this.id = id;
    this.name = Chat.format(name);
    this.description = new ArrayList<>(description.size());
    for (final String line : description) {
      this.description.add(Chat.format(line));
    }
    this.cost = cost;
    this.commands = commands;
    this.material = material;
    this.itemAmount = itemAmount;
    this.purchases = purchases;
  }

  public ItemStack createItem() {

    final ItemStack item = new ItemStack(material, itemAmount);
    final ItemMeta meta = item.getItemMeta();
    if (meta != null) {
      meta.setDisplayName(name);
      final ArrayList<String> lore = new ArrayList<>(description);

      lore.add("");
      lore.add(Main.inst.getLanguage().shopCost(cost));
      lore.add(Main.inst.getLanguage().clickToPurchase());
      meta.setLore(lore);
      meta.getPersistentDataContainer().set(Main.inst.itemKey(), PersistentDataType.INTEGER, id);

      item.setItemMeta(meta);
    }

    return item;
  }

  @Override
  public int compareTo(final ShopItem o) {

    return this.id - o.id;
  }
}
