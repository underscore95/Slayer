package me.unfear.Slayer.assignment;

import com.github.stefvanschie.inventoryframework.gui.GuiItem;
import com.github.stefvanschie.inventoryframework.gui.type.ChestGui;
import com.github.stefvanschie.inventoryframework.pane.Pane.Priority;
import com.github.stefvanschie.inventoryframework.pane.StaticPane;
import com.github.stefvanschie.inventoryframework.pane.util.Slot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import me.unfear.Slayer.Chat;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.Progression;
import me.unfear.Slayer.SlayerTask;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Displays assignment management options and confirmations.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class AssignmentMenu {

  private AssignmentMenu() {}

  private static String msg(final String key, final String fallback) {
    return me.unfear.Slayer.Language.message(key, fallback);
  }

  private static ItemStack item(
      final Material material, final String title, final List<String> lore) {

    final ItemStack stack = new ItemStack(material);
    final var meta = stack.getItemMeta();
    meta.setDisplayName(Chat.format(title));
    meta.setLore(lore);
    stack.setItemMeta(meta);
    return stack;
  }

  private static void action(final Player p, final String command, final int page) {

    p.performCommand("slayerassignment " + command);
    open(p, page);
  }

  public static void open(final Player p, final int requested) {

    if (!p.hasPermission("slayer.open")) return;
    final PlayerData d = Progression.data(p.getUniqueId());
    final AssignmentProfile a = d.assignmentProfile;
    final List<SlayerTask> tasks = new ArrayList<>(Main.inst.getSlayerLoader().getSlayerTasks());
    tasks.sort(Comparator.comparingInt(SlayerTask::getId));
    final int page = Math.max(0, Math.min(requested, Math.max(0, (tasks.size() - 1) / 45)));
    final ChestGui gui = new ChestGui(6, msg("assignment-title", "Assignments"));
    gui.setOnGlobalClick(e -> e.setCancelled(true));
    final StaticPane pane = new StaticPane(9, 6, Priority.NORMAL);
    for (int i = page * 45; i < Math.min(tasks.size(), (page + 1) * 45); i++) {
      final SlayerTask t = tasks.get(i);
      final int id = t.getId(), slot = i - page * 45;
      final boolean blocked = a.blocked.contains(id), preferred = a.preferred.contains(id);
      pane.addItem(
          new GuiItem(
              item(
                  blocked ? Material.BARRIER : preferred ? Material.GOLD_INGOT : Material.PAPER,
                  t.getName(),
                  List.of(
                      msg("assignment-block-click", "&7Left: block/unblock")
                          + " ("
                          + AssignmentService.setting("block-cost", 100)
                          + ")",
                      msg("assignment-prefer-click", "&7Right: prefer/unprefer")
                          + " ("
                          + AssignmentService.setting("prefer-cost", 75)
                          + ")")),
              e -> {
                if (e.getClick() == org.bukkit.event.inventory.ClickType.LEFT) {
                  action(p, (blocked ? "unblock " : "block ") + id, page);
                }
                if (e.getClick() == org.bukkit.event.inventory.ClickType.RIGHT) {
                  action(p, (preferred ? "unprefer " : "prefer ") + id, page);
                }
              }),
          slot % 9,
          slot / 9);
    }
    pane.addItem(
        new GuiItem(
            item(Material.ARROW, msg("previous", "Previous"), List.of()), e -> open(p, page - 1)),
        0,
        5);
    pane.addItem(
        new GuiItem(
            item(
                Material.BARRIER,
                msg("assignment-skip", "Skip assignment"),
                List.of("" + AssignmentService.setting("skip-cost", 30))),
            e -> confirm(p, "skip", page)),
        2,
        5);
    pane.addItem(
        new GuiItem(
            item(
                Material.IRON_SWORD,
                msg("assignment-extend", "Extend assignment"),
                List.of("" + AssignmentService.setting("extend-cost", 50))),
            e -> confirm(p, "extend", page)),
        3,
        5);
    pane.addItem(
        new GuiItem(
            item(
                Material.BOOK,
                msg("assignment-info", "Streak / best / block slots"),
                List.of(
                    a.streak + " / " + a.longest,
                    a.blocked.size() + " / " + AssignmentService.slots(d),
                    "" + d.getPoints()))),
        4,
        5);
    pane.addItem(
        new GuiItem(
            item(Material.COMPASS, msg("assignment-reputation", "Master reputation"), List.of()),
            e -> reputation(p, page)),
        5,
        5);
    pane.addItem(
        new GuiItem(item(Material.ARROW, msg("next", "Next"), List.of()), e -> open(p, page + 1)),
        8,
        5);
    gui.addPane(Slot.fromXY(0, 0), pane);
    gui.show(p);
  }

  private static void confirm(final Player p, final String op, final int page) {

    final ChestGui gui = new ChestGui(1, msg("assignment-confirm", "Confirm action"));
    gui.setOnGlobalClick(e -> e.setCancelled(true));
    final StaticPane pane = new StaticPane(9, 1, Priority.NORMAL);
    pane.addItem(
        new GuiItem(
            item(Material.LIME_WOOL, msg("assignment-confirm", "Confirm action"), List.of()),
            e -> action(p, op, page)),
        3,
        0);
    pane.addItem(
        new GuiItem(
            item(Material.RED_WOOL, msg("previous", "Back"), List.of()), e -> open(p, page)),
        5,
        0);
    gui.addPane(Slot.fromXY(0, 0), pane);
    gui.show(p);
  }

  private static void reputation(final Player p, final int page) {

    p.performCommand("slayerassignment reputation");
    p.closeInventory();
  }
}
