package me.unfear.Slayer.arsenal;

import static me.unfear.Slayer.arsenal.ArsenalService.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.menus.SlayerMenu;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Presents equipment browsing, previews, crafting confirmations, and collection interfaces.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
final class ArsenalMenu {

  private final ArsenalService service;

  ArsenalMenu(final ArsenalService service) {
    this.service = service;
  }

  private Entry button(
      final Material m, final String key, final String fallback, final Runnable action) {
    return new Entry(m, ui(key, fallback), List.of(), action);
  }

  void open(final Player p, final String category, final int page) {

    final List<Entry> entries = new ArrayList<>();
    if (category.equals("sets")) {
      entries.addAll(service.setEntries(p));
    } else if (category.equals("bonuses")) {
      entries.addAll(service.bonusEntries(p));
    } else if (category.equals("components")) {
      for (final String id : service.componentIds()) {
        entries.add(
            new Entry(service.componentMaterial(id), service.componentName(id), List.of(id), null));
      }
    } else {
      for (final ArsenalService.Definition d : service.all()) {
        final boolean armor =
            Set.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)
                .contains(d.slot());
        if (category.equals("weapons") && armor
            || category.equals("armor") && !armor
            || category.equals("upgrades") && service.parent(d.id()) == null) {
          continue;
        }
        final List<String> lore = new ArrayList<>();
        if (category.equals("collection")) {
          lore.add(ui("acquired", "&7Acquired: ") + service.acquired(p, d.id()));
          lore.add(ui("upgraded", "&7Upgraded: ") + service.upgraded(p, d.id()));
        } else {
          lore.add(
              ui(
                  service.allows(p, d) ? "unlocked" : "locked",
                  service.allows(p, d) ? "&aUnlocked" : "&cLocked"));
        }
        entries.add(
            new Entry(
                d.material(), d.name(), lore, () -> preview(p, d.id(), category, page, false)));
      }
    }
    final int last = Math.max(0, (entries.size() - 1) / 36);
    final int current = Math.max(0, Math.min(page, last));
    final View v = new View(p, ui("title", "Slayer Arsenal"));
    final String[] categories = {
      "all", "weapons", "armor", "components", "upgrades", "sets", "collection", "bonuses"
    };
    final Material[] icons = {
      Material.BOOK,
      Material.IRON_SWORD,
      Material.IRON_HELMET,
      Material.AMETHYST_SHARD,
      Material.ANVIL,
      Material.IRON_CHESTPLATE,
      Material.WRITABLE_BOOK,
      Material.BLAZE_POWDER
    };
    for (int i = 0; i < categories.length; i++) {
      final String c = categories[i];
      v.put(i, button(icons[i], c, c, () -> open(p, c, 0)));
    }
    for (int i = current * 36; i < Math.min(entries.size(), current * 36 + 36); i++) {
      v.put(9 + i - current * 36, entries.get(i));
    }
    if (current > 0) {
      v.put(
          45, button(Material.ARROW, "previous", "Previous", () -> open(p, category, current - 1)));
    }
    v.put(
        49,
        new Entry(
            Material.BOOK,
            ui("page", "Page ") + (current + 1) + "/" + (last + 1),
            List.of(
                ui("discovered", "Discovered: ")
                    + service.discovered(p)
                    + "/"
                    + service.all().size()),
            null));
    v.put(
        48,
        button(
            Material.OAK_DOOR,
            "back",
            "Back",
            () ->
                SlayerMenu.create(p, Main.inst.getSlayerLoader().getPlayerData(p.getUniqueId()))
                    .show(p)));
    if (current < last) {
      v.put(53, button(Material.ARROW, "next", "Next", () -> open(p, category, current + 1)));
    }
    p.openInventory(v.inventory);
  }

  private void preview(
      final Player p,
      final String id,
      final String category,
      final int page,
      final boolean confirm) {

    final ArsenalService.Definition d = service.definition(id);
    if (d == null) {
      open(p, category, page);
      return;
    }
    final View v =
        new View(
            p,
            ui(
                confirm ? "confirm-title" : "preview-title",
                confirm ? "Confirm Arsenal transaction" : "Equipment preview"));
    final List<String> lines = service.preview(p, d);
    v.put(4, new Entry(d.material(), d.name(), List.of(id), null));
    // Each detail line has its own slot, avoiding oversized item tooltips.
    for (int i = 0; i < Math.min(36, lines.size()); i++) {
      v.put(9 + i, new Entry(Material.PAPER, lines.get(i), List.of(), null));
    }
    if (lines.size() > 36) {
      v.put(
          46,
          new Entry(
              Material.PAPER,
              ui("more", "More details: /slayerarsenal info ") + id,
              List.of(),
              () -> service.showDetails(p, id)));
    }
    if (service.parent(id) != null) {
      v.put(
          0,
          button(
              Material.ANVIL,
              "parent-link",
              "Previous tier",
              () -> preview(p, service.parent(id), category, page, false)));
    }
    final List<ArsenalService.Definition> children =
        service.all().stream().filter(child -> id.equals(service.parent(child.id()))).toList();
    if (!children.isEmpty()) {
      v.put(
          8,
          button(
              Material.ANVIL,
              "children",
              "Next tiers",
              () -> upgradeChoices(p, id, category, page)));
    }
    v.put(
        45,
        button(
            Material.ARROW,
            "back",
            "Back",
            () -> {
              if (confirm) {
                preview(p, id, category, page, false);
              } else open(p, category, page);
            }));
    v.put(
        49,
        button(
            Material.EMERALD,
            confirm ? "confirm" : service.parent(id) == null ? "craft" : "upgrade",
            confirm ? "Confirm" : service.parent(id) == null ? "Craft" : "Upgrade",
            () -> {
              if (!confirm) {
                preview(p, id, category, page, true);
              } else {
                if (service.definition(id) != d) {
                  preview(p, id, category, page, false);
                  return;
                }
                service.transact(p, id);
                if (p.isOnline() && p.getOpenInventory().getTopInventory() == v.inventory) {
                  preview(p, id, category, page, false);
                }
              }
            }));
    p.openInventory(v.inventory);
  }

  private void upgradeChoices(
      final Player p, final String id, final String category, final int page) {

    upgradeChoices(p, id, category, page, 0);
  }

  private void upgradeChoices(
      final Player p,
      final String id,
      final String category,
      final int page,
      final int branchPage) {

    final List<ArsenalService.Definition> children =
        service.all().stream().filter(child -> id.equals(service.parent(child.id()))).toList();
    final View v = new View(p, ui("children", "Next tiers"));
    final int current = Math.max(0, Math.min(branchPage, Math.max(0, (children.size() - 1) / 45)));
    for (int i = current * 45; i < Math.min(children.size(), current * 45 + 45); i++) {
      final var d = children.get(i);
      v.put(
          i - current * 45,
          new Entry(
              d.material(), d.name(), List.of(), () -> preview(p, d.id(), category, page, false)));
    }
    v.put(49, button(Material.ARROW, "back", "Back", () -> preview(p, id, category, page, false)));
    if (current > 0) {
      v.put(
          45,
          button(
              Material.ARROW,
              "previous",
              "Previous",
              () -> upgradeChoices(p, id, category, page, current - 1)));
    }
    if ((current + 1) * 45 < children.size()) {
      v.put(
          53,
          button(
              Material.ARROW,
              "next",
              "Next",
              () -> upgradeChoices(p, id, category, page, current + 1)));
    }
    p.openInventory(v.inventory);
  }

  void click(final InventoryClickEvent e) {

    if (!(e.getView().getTopInventory().getHolder() instanceof final View v)) return;
    e.setCancelled(true);
    if (!(e.getWhoClicked() instanceof final Player p)
        || !v.owner.equals(p.getUniqueId())
        || e.getRawSlot() < 0
        || e.getRawSlot() >= 54
        || e.getClick() != ClickType.LEFT) {
      return;
    }
    final Runnable action = v.actions.get(e.getRawSlot());
    if (action == null) return;
    // Opening a new inventory during InventoryClickEvent is unsafe on Bukkit.
    Bukkit.getScheduler()
        .runTask(
            Main.inst,
            () -> {
              if (p.isOnline() && p.getOpenInventory().getTopInventory() == v.inventory)
                action.run();
            });
  }

  void drag(final InventoryDragEvent e) {

    if (e.getView().getTopInventory().getHolder() instanceof View) e.setCancelled(true);
  }

  void close() {

    for (final Player p : Bukkit.getOnlinePlayers()) {
      if (p.getOpenInventory().getTopInventory().getHolder() instanceof View) p.closeInventory();
    }
  }

  record Entry(Material material, String name, List<String> lore, Runnable action) {}

  private static final class View implements InventoryHolder {

    final UUID owner;
    final Map<Integer, Runnable> actions = new HashMap<>();
    Inventory inventory;

    View(final Player p, final String title) {

      owner = p.getUniqueId();
      inventory = Bukkit.createInventory(this, 54, title);
    }

    public Inventory getInventory() {
      return inventory;
    }

    void put(final int slot, final Entry e) {

      final ItemStack item = new ItemStack(e.material());
      final ItemMeta meta = item.getItemMeta();
      meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', e.name()));
      meta.setLore(e.lore());
      item.setItemMeta(meta);
      inventory.setItem(slot, item);
      if (e.action() != null) actions.put(slot, e.action());
    }
  }
}
