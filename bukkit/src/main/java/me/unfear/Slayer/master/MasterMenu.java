package me.unfear.Slayer.master;

import com.github.stefvanschie.inventoryframework.gui.GuiItem;
import com.github.stefvanschie.inventoryframework.gui.type.ChestGui;
import com.github.stefvanschie.inventoryframework.pane.Pane.Priority;
import com.github.stefvanschie.inventoryframework.pane.StaticPane;
import com.github.stefvanschie.inventoryframework.pane.util.Slot;
import java.util.List;
import me.unfear.Slayer.Chat;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.Progression;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Presents master selection and related player interfaces.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class MasterMenu {

  private static ItemStack item(
      final Material material, final String name, final List<String> lore) {

    final ItemStack i = new ItemStack(material);
    final ItemMeta meta = i.getItemMeta();
    meta.setDisplayName(Chat.format(name));
    meta.setLore(lore);
    i.setItemMeta(meta);
    return i;
  }

  private static List<String> lore(final SlayerMaster m, final PlayerData d) {

    final List<String> lines =
        new java.util.ArrayList<>(Main.inst.getUnlocks().details("slayer:master/" + m.id(), d));
    lines.add(
        me.unfear.Slayer.Language.message("MASTERS.XP", "&7XP multiplier: ") + m.experience());
    lines.add(
        me.unfear.Slayer.Language.message("MASTERS.POINTS", "&7Points multiplier: ") + m.points());
    final ReputationTier tier = Main.inst.getMasters().tier(m.id(), d);
    lines.add(
        me.unfear.Slayer.Language.message("MASTERS.TIER", "&7Reputation tier: ")
            + Chat.format(tier.name()));
    lines.add(me.unfear.Slayer.Language.message("MASTERS.SHOP_HINT", "&7Right-click to open shop"));
    return lines;
  }

  public static void open(final Player p, final int page) {

    final PlayerData d = Progression.data(p.getUniqueId());
    final List<SlayerMaster> masters = Main.inst.getMasters().all();
    final ChestGui gui =
        new ChestGui(6, me.unfear.Slayer.Language.message("MASTERS.TITLE", "Slayer Masters"));
    gui.setOnGlobalClick(e -> e.setCancelled(true));
    final StaticPane pane = new StaticPane(9, 6, Priority.NORMAL);
    for (int i = page * 45; i < Math.min(masters.size(), (page + 1) * 45); i++) {
      final SlayerMaster m = masters.get(i);
      final int slot = i - page * 45;
      final boolean allowed = Main.inst.getUnlocks().allows("slayer:master/" + m.id(), p, d);
      pane.addItem(
          new GuiItem(
              item(allowed ? Material.IRON_SWORD : Material.BARRIER, m.name(), lore(m, d)),
              e -> {
                if (e.isRightClick()) {
                  if (Main.inst.getUnlocks().allows("slayer:master/" + m.id(), p, d)) {
                    me.unfear.Slayer.menus.SlayerShopMenu.create(p, d, 0, m.id()).show(p);
                  }
                  return;
                }
                if (Main.inst.getMasters().assign(p, d, m.id())) p.closeInventory();
              }),
          slot % 9,
          slot / 9);
    }
    if (page > 0) {
      pane.addItem(
          new GuiItem(
              item(
                  Material.ARROW,
                  me.unfear.Slayer.Language.message("GENERAL.PREVIOUS", "Previous"),
                  List.of()),
              e -> open(p, page - 1)),
          0,
          5);
    }
    if ((page + 1) * 45 < masters.size()) {
      pane.addItem(
          new GuiItem(
              item(
                  Material.ARROW,
                  me.unfear.Slayer.Language.message("GENERAL.NEXT", "Next"),
                  List.of()),
              e -> open(p, page + 1)),
          8,
          5);
    }
    gui.addPane(Slot.fromXY(0, 0), pane);
    gui.show(p);
  }
}
