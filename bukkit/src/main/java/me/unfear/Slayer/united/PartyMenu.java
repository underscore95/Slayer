package me.unfear.Slayer.united;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.Progression;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Presents party management, invitations, and public party browsing interfaces.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class PartyMenu implements Listener {

  private static final int PAGE = 36;

  private static String msg(final String key, final String fallback) {
    return Progression.message("party-ui-" + key, fallback);
  }

  private static void command(
      final PartyService service,
      final Player p,
      final String action,
      final String next,
      final int page) {

    if (!service.available(p)) {
      p.closeInventory();
      return;
    }
    p.performCommand("slayerparty " + action);
    open(service, p, next, page);
  }

  public static void open(
      final PartyService service, final Player p, final String screen, final int requested) {

    if (!service.available(p)) return;
    final UUID id = p.getUniqueId();
    final var party = service.party(id);
    final View v = new View(p, msg(screen, "Slayer Parties"));
    final List<UUID> entries = new ArrayList<>();
    switch (screen) {
      case "browse" ->
          service.parties().stream()
              .filter(PartyRegistry.Party::open)
              .map(PartyRegistry.Party::leader)
              .forEach(entries::add);
      case "inbox" -> entries.addAll(service.invitations(id));
      case "invite" ->
          Bukkit.getOnlinePlayers().stream()
              .filter(q -> !q.getUniqueId().equals(id) && service.party(q.getUniqueId()) == null)
              .map(Player::getUniqueId)
              .forEach(entries::add);
      case "members" -> {
        if (party != null) entries.addAll(party.members());
      }
      default -> {}
    }
    final int page = Math.max(0, Math.min(requested, Math.max(0, (entries.size() - 1) / PAGE)));
    for (int i = page * PAGE; i < Math.min(entries.size(), (page + 1) * PAGE); i++) {
      final UUID target = entries.get(i);
      final String name = service.name(target);
      final int slot = i % PAGE;
      switch (screen) {
        case "browse" -> {
          final var group = service.party(target);
          if (group != null) {
            v.item(
                slot,
                Material.PLAYER_HEAD,
                name,
                () -> {
                  if (Objects.equals(group, service.party(target))) {
                    command(service, p, "join " + target, "home", 0);
                  } else {
                    open(service, p, "browse", page);
                  }
                },
                group.members().size() + "/" + service.capacity());
          }
        }
        case "inbox" ->
            v.item(slot, Material.PAPER, name, () -> choice(service, p, target, "inbox"));
        case "invite" ->
            v.item(
                slot,
                Material.PLAYER_HEAD,
                name,
                () -> command(service, p, "invite " + name, "invite", page));
        case "members" ->
            v.item(
                slot,
                Material.PLAYER_HEAD,
                name,
                () -> {
                  if (Objects.equals(party, service.party(id))) {
                    choice(service, p, target, "members");
                  } else {
                    open(service, p, "home", 0);
                  }
                },
                party.ready().contains(target)
                    ? msg("ready", "&aReady")
                    : msg("not-ready", "&7Not ready"),
                target.equals(party.leader())
                    ? msg("leader", "&6Leader")
                    : msg("member", "&7Member"));
      }
    }
    if (screen.equals("home")) {
      if (party == null) {
        v.item(
            10,
            Material.EMERALD,
            msg("create", "&aCreate party"),
            () -> command(service, p, "create", "home", 0));
        v.item(
            12,
            Material.COMPASS,
            msg("browse", "Public parties"),
            () -> open(service, p, "browse", 0));
        v.item(
            14,
            Material.PAPER,
            msg("inbox", "Invitations"),
            () -> open(service, p, "inbox", 0),
            Integer.toString(service.invitations(id).size()));
      } else {
        v.item(
            10,
            Material.PLAYER_HEAD,
            msg("members", "Members"),
            () -> open(service, p, "members", 0),
            party.members().size() + "/" + service.capacity());
        v.item(
            12,
            Material.LIME_DYE,
            party.ready().contains(id) ? msg("ready", "&aReady") : msg("not-ready", "&7Not ready"),
            () -> command(service, p, "ready", "home", 0));
        v.item(
            16, Material.OAK_DOOR, msg("leave", "Leave party"), () -> confirm(service, p, "leave"));
        if (party.leader().equals(id)) {
          v.item(
              14,
              Material.PAPER,
              msg("invite", "Invite player"),
              () -> open(service, p, "invite", 0));
          v.item(
              22,
              Material.LEVER,
              party.open() ? msg("public", "Public") : msg("private", "Private"),
              () -> command(service, p, party.open() ? "private" : "public", "home", 0));
          v.item(
              24,
              Material.BARRIER,
              msg("disband", "Disband party"),
              () -> confirm(service, p, "disband"));
        }
      }
    } else {
      if (page > 0) {
        v.item(
            45,
            Material.ARROW,
            msg("previous", "Previous"),
            () -> open(service, p, screen, page - 1));
      }
      if ((page + 1) * PAGE < entries.size()) {
        v.item(53, Material.ARROW, msg("next", "Next"), () -> open(service, p, screen, page + 1));
      }
    }
    v.item(
        49,
        Material.ARROW,
        msg("back", "Back"),
        () -> {
          if (screen.equals("home")) {
            p.performCommand("slayer");
          } else open(service, p, "home", 0);
        });
    p.openInventory(v.inventory);
  }

  private static void choice(
      final PartyService service, final Player p, final UUID target, final String screen) {

    final View v = new View(p, service.name(target));
    if (screen.equals("inbox")) {
      v.item(
          20,
          Material.LIME_DYE,
          msg("accept", "Accept"),
          () -> command(service, p, "accept " + target, "home", 0));
      v.item(
          24,
          Material.RED_DYE,
          msg("decline", "Decline"),
          () -> command(service, p, "decline " + target, "inbox", 0));
    } else {
      final var party = service.party(p.getUniqueId());
      if (party != null
          && party.leader().equals(p.getUniqueId())
          && !target.equals(p.getUniqueId())
          && party.members().contains(target)) {
        v.item(
            20,
            Material.GOLD_INGOT,
            msg("promote", "Transfer leadership"),
            () -> confirm(service, p, "promote " + target));
        v.item(
            24,
            Material.BARRIER,
            msg("kick", "Remove member"),
            () -> confirm(service, p, "kick " + target));
      }
    }
    v.item(49, Material.ARROW, msg("back", "Back"), () -> open(service, p, screen, 0));
    p.openInventory(v.inventory);
  }

  private static void confirm(final PartyService service, final Player p, final String action) {

    final var expected = service.party(p.getUniqueId());
    final View v = new View(p, msg("confirm", "Confirm party action"));
    v.item(
        20,
        Material.LIME_DYE,
        msg("confirm", "Confirm party action"),
        () -> {
          if (Objects.equals(expected, service.party(p.getUniqueId()))) {
            command(service, p, action, "home", 0);
          } else {
            open(service, p, "home", 0);
          }
        });
    v.item(24, Material.RED_DYE, msg("cancel", "Cancel"), () -> open(service, p, "home", 0));
    p.openInventory(v.inventory);
  }

  @EventHandler
  public void click(final InventoryClickEvent event) {

    if (!(event.getView().getTopInventory().getHolder() instanceof final View v)) return;
    event.setCancelled(true);
    if (!(event.getWhoClicked() instanceof final Player p)
        || !v.owner.equals(p.getUniqueId())
        || !event.isLeftClick()
        || event.isShiftClick()) {
      return;
    }
    final Runnable action = v.actions.get(event.getRawSlot());
    if (action != null) {
      Bukkit.getScheduler()
          .runTask(
              Main.inst,
              () -> {
                if (p.isOnline()
                    && p.getOpenInventory().getTopInventory() == v.inventory
                    && Main.inst.getParties().available(p)) {
                  action.run();
                }
              });
    }
  }

  @EventHandler
  public void drag(final InventoryDragEvent event) {

    if (event.getView().getTopInventory().getHolder() instanceof View) event.setCancelled(true);
  }

  private static final class View implements InventoryHolder {

    final UUID owner;
    final Inventory inventory;
    final Map<Integer, Runnable> actions = new HashMap<>();

    View(final Player p, final String title) {

      owner = p.getUniqueId();
      inventory = Bukkit.createInventory(this, 54, title);
    }

    public Inventory getInventory() {
      return inventory;
    }

    void item(
        final int slot,
        final Material material,
        final String title,
        final Runnable action,
        final String... lore) {

      final ItemStack item = new ItemStack(material);
      final var meta = item.getItemMeta();
      meta.setDisplayName(title);
      meta.setLore(Arrays.asList(lore));
      item.setItemMeta(meta);
      inventory.setItem(slot, item);
      if (action != null) actions.put(slot, action);
    }
  }
}
