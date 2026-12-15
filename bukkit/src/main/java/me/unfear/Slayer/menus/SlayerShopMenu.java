package me.unfear.Slayer.menus;

import com.github.stefvanschie.inventoryframework.gui.GuiItem;
import com.github.stefvanschie.inventoryframework.gui.type.ChestGui;
import com.github.stefvanschie.inventoryframework.pane.OutlinePane;
import com.github.stefvanschie.inventoryframework.pane.PaginatedPane;
import com.github.stefvanschie.inventoryframework.pane.Pane;
import com.github.stefvanschie.inventoryframework.pane.StaticPane;
import com.github.stefvanschie.inventoryframework.pane.util.Slot;
import java.util.ArrayList;
import java.util.List;
import me.unfear.Slayer.Language;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.ShopItem;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Displays Slayer shop rewards and purchase options.
 *
 * @author creatorfromhell
 */
public class SlayerShopMenu {

  private static final Language lang = Main.inst.getLanguage();

  private static boolean visible(final int id, final String master) {
    final List<String> shops = Main.inst.getConfig().getStringList("shop." + id + ".master-shops");
    return master == null ? shops.isEmpty() : shops.contains(master);
  }

  private static ArrayList<ItemStack> getShopItems(
      final Player player, final PlayerData data, final String master) {

    final ArrayList<ItemStack> items = new ArrayList<>();
    for (final ShopItem shopItem : Main.inst.getSlayerLoader().getShopItems()) {
      if (!visible(shopItem.id(), master)) continue;
      if (!data.getShopItemsPurchased().containsKey(shopItem.id())) {
        data.getShopItemsPurchased().put(shopItem.id(), 0);
      }

      // can player buy more of this item? if no then don't show it
      if (data.getShopItemsPurchased().getOrDefault(shopItem.id(), 0) < shopItem.purchases()
          || shopItem.purchases() == -1) {
        final ItemStack item = shopItem.createItem();
        final ItemMeta meta = item.getItemMeta();
        if (meta != null) {
          final List<String> lore = meta.getLore() == null ? new ArrayList<>() : meta.getLore();
          if (shopItem.cost() > data.getPoints()) {
            if (!lore.isEmpty()) {
              lore.remove(lore.size() - 1);
            }
            lore.add(Main.inst.getLanguage().tooExpensive());
          }
          lore.addAll(Main.inst.getUnlocks().details("slayer:shop/" + shopItem.id(), data));
          if (!Main.inst.getUnlocks().allows("slayer:shop/" + shopItem.id(), player, data))
            lore.add(
                me.unfear.Slayer.Progression.message("unlock-locked", "&cRequirements not met."));
          meta.setLore(lore);
        }
        item.setItemMeta(meta);
        items.add(item);
      }
    }

    return items;
  }

  public static ChestGui create(final Player player, final PlayerData data, final int page) {

    return create(player, data, page, null);
  }

  public static ChestGui create(
      final Player player, final PlayerData data, final int page, final String master) {
    final ItemStack background = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
    final ItemMeta backgroundMeta = background.getItemMeta();
    if (backgroundMeta != null) {
      backgroundMeta.setDisplayName(ChatColor.RED + " ");
      background.setItemMeta(backgroundMeta);
    }

    final ItemStack prevArrow = new ItemStack(Material.ARROW);
    final ItemMeta prevArrowMeta = prevArrow.getItemMeta();
    if (prevArrowMeta != null) {
      prevArrowMeta.setDisplayName(Main.inst.getLanguage().previousPage());
      prevArrow.setItemMeta(prevArrowMeta);
    }

    final ItemStack nextArrow = new ItemStack(Material.ARROW);
    final ItemMeta nextArrowMeta = nextArrow.getItemMeta();
    if (nextArrowMeta != null) {
      nextArrowMeta.setDisplayName(Main.inst.getLanguage().nextPage());
      nextArrow.setItemMeta(nextArrowMeta);
    }

    // points
    final ItemStack points = new ItemStack(Material.GOLD_NUGGET);
    final ItemMeta pointsMeta = points.getItemMeta();
    if (pointsMeta != null) {
      pointsMeta.setDisplayName(lang.slayerPoints(data.getPoints()));
      points.setItemMeta(pointsMeta);
    }

    // back
    final ItemStack backButton = new ItemStack(Material.ARROW);
    final ItemMeta backButtonMeta = backButton.getItemMeta();
    if (backButtonMeta != null) {
      backButtonMeta.setDisplayName(lang.shopGuiBackName());
      backButtonMeta.setLore(lang.shopGuiBackLore());
    }
    backButton.setItemMeta(backButtonMeta);

    final ChestGui gui =
        new ChestGui(
            6,
            master == null
                ? Main.inst.getLanguage().shopGuiTitle()
                : me.unfear.Slayer.Progression.message("master-shop-title", "Master Shop: ")
                    + master);

    gui.setOnGlobalClick(event -> event.setCancelled(true));

    final PaginatedPane pages = new PaginatedPane(9, 5, Pane.Priority.NORMAL);
    pages.populateWithItemStacks(getShopItems(player, data, master));
    pages.setOnClick(
        event -> {
          final ItemStack currentItem = event.getCurrentItem();
          if (currentItem == null) return;

          // purchase item
          if (!currentItem.hasItemMeta()) return;

          final ItemMeta meta = currentItem.getItemMeta();
          if (meta == null) return;

          if (!meta.getPersistentDataContainer()
              .has(Main.inst.itemKey(), PersistentDataType.INTEGER)) {
            return;
          }

          final int id =
              meta.getPersistentDataContainer()
                  .getOrDefault(Main.inst.itemKey(), PersistentDataType.INTEGER, -1);
          if (id == -1) return;

          final ShopItem shopItem = Main.inst.getSlayerLoader().getShopItem(id);
          if (shopItem == null || !visible(id, master)) {
            return;
          }
          if (master != null
              && !Main.inst.getUnlocks().allows("slayer:master/" + master, player, data)) return;
          // can player buy more of this item? shouldn't be shown, but just in case
          if (data.getShopItemsPurchased().getOrDefault(shopItem.id(), 0) >= shopItem.purchases()
              && shopItem.purchases() != -1) {
            return;
          }
          // can player afford this item?
          if (!Main.inst.getUnlocks().allows("slayer:shop/" + id, player, data)) {
            player.sendMessage(
                me.unfear.Slayer.Progression.message("unlock-locked", "&cRequirements not met."));
            return;
          }
          if (data.getPoints() < shopItem.cost()) return;

          // player is able to buy it, so buy it
          data.setPoints(data.getPoints() - shopItem.cost());
          data.getShopItemsPurchased()
              .put(shopItem.id(), data.getShopItemsPurchased().get(shopItem.id()) + 1);
          data.save();
          for (final String command : shopItem.commands()) {
            Bukkit.getServer()
                .dispatchCommand(
                    Bukkit.getConsoleSender(),
                    command.replace("%player%", event.getWhoClicked().getName()));
          }

          create(player, data, 0, master).show(event.getWhoClicked());
          event
              .getWhoClicked()
              .sendMessage(Main.inst.getLanguage().transactionComplete(shopItem.cost()));
        });

    gui.addPane(Slot.fromXY(0, 0), pages);

    final OutlinePane backgroundPane = new OutlinePane(9, 1, Pane.Priority.NORMAL);
    backgroundPane.addItem(new GuiItem(background));
    backgroundPane.setRepeat(true);
    backgroundPane.setPriority(Pane.Priority.LOWEST);

    gui.addPane(Slot.fromXY(0, 5), backgroundPane);

    if (pages.getPages() == 0) pages.addPane(0, Slot.fromXY(0, 0), new StaticPane(9, 5));
    pages.setPage(page);
    gui.update();

    final StaticPane navigation = new StaticPane(9, 1, Pane.Priority.NORMAL);
    if (page > 0) {
      navigation.addItem(
          new GuiItem(
              prevArrow,
              event -> {
                if (pages.getPage() > 0) {
                  create(player, data, page - 1, master).show(event.getWhoClicked());
                }
              }),
          6,
          0);
    }

    if (pages.getPage() < pages.getPages() - 1) {
      navigation.addItem(
          new GuiItem(
              new ItemStack(nextArrow),
              event -> {
                if (pages.getPage() < pages.getPages() - 1) {
                  create(player, data, page + 1, master).show(event.getWhoClicked());
                }
              }),
          7,
          0);
    }

    final String backButtonCommand =
        Main.inst.getSlayerLoader().getShopBackCommand(player.getName());
    if (!backButtonCommand.equalsIgnoreCase("none")) {
      navigation.addItem(
          new GuiItem(
              backButton,
              event ->
                  Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), backButtonCommand)),
          0,
          0);
    }

    navigation.addItem(new GuiItem(points), 4, 0);

    gui.addPane(Slot.fromXY(0, 5), navigation);

    return gui;
  }
}
