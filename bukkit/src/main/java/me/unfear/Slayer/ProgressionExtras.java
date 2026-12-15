package me.unfear.Slayer;

import com.github.stefvanschie.inventoryframework.gui.GuiItem;
import com.github.stefvanschie.inventoryframework.gui.type.ChestGui;
import com.github.stefvanschie.inventoryframework.pane.StaticPane;
import com.github.stefvanschie.inventoryframework.pane.util.Slot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Coordinates supplementary progression features including boosts, statistics, and milestones.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class ProgressionExtras {

  private ProgressionExtras() {}

  private static ConfigurationSection config() {
    return Main.inst.getConfig();
  }

  private static String msg(final String key, final String fallback) {
    return me.unfear.Slayer.Language.message(key, fallback);
  }

  private static YamlConfiguration read(final UUID id) {
    return ProgressionStore.read(id);
  }

  private static boolean save(final UUID id, final YamlConfiguration y) {

    ProgressionStore.mark(id);
    return ProgressionStore.flush(id);
  }

  public static boolean boost(final UUID id, final double factor, final long minutes) {

    if (!Double.isFinite(factor) || factor < 1 || minutes < 1 || minutes > 525600) return false;
    final YamlConfiguration y = read(id);
    y.set("boost.factor", factor);
    y.set("boost.until", System.currentTimeMillis() + minutes * 60000L);
    return save(id, y);
  }

  public static double multiplier(final PlayerData d) {

    final Player p = Bukkit.getPlayer(d.getPlayer());
    double permission = 1, world = 1;
    final ConfigurationSection perms =
        config().getConfigurationSection("progression.permission-multipliers");
    if (p != null) {
      if (perms != null) {
        for (final String k : perms.getKeys(false)) {
          if (p.hasPermission(k.replace(':', '.'))) {
            permission = Math.max(permission, ProgressionMath.factor(perms.getDouble(k, 1)));
          }
        }
      }
      world = config().getDouble("progression.world-multipliers." + p.getWorld().getName(), 1);
    }
    final YamlConfiguration y = read(d.getPlayer());
    final double boost =
        y.getLong("boost.until") > System.currentTimeMillis() ? y.getDouble("boost.factor", 1) : 1;
    return ProgressionMath.stack(
        config().getString("progression.stacking", "MULTIPLICATIVE").toUpperCase(Locale.ROOT),
        config().getDouble("progression.global-multiplier", 1),
        permission,
        world,
        boost,
        ProgressionSchedule.factor(
            config().getConfigurationSection("progression.events"), java.time.Instant.now()));
  }

  public static int virtualLevel(final PlayerData d) {

    if (!config().getBoolean("progression.virtual-levels", false)) return d.getLevel();
    final ConfigurationSection section = config().getConfigurationSection("progression");
    if (section == null) return d.getLevel();
    final YamlConfiguration copy = new YamlConfiguration();
    for (final String k : section.getKeys(true)) {
      if (!section.isConfigurationSection(k)) copy.set(k, section.get(k));
    }
    copy.set(
        "max-level",
        Math.max(
            Progression.curve().getMaxLevel(),
            Math.min(1000, config().getInt("progression.virtual-max-level", 120))));
    try {
      return new SlayerExperience(copy).getLevel(d.getExperience());
    } catch (final IllegalArgumentException e) {
      return d.getLevel();
    }
  }

  public static void changed(final PlayerData d, final long old, final String source) {

    final UUID id = d.getPlayer();
    final YamlConfiguration y = read(id);
    final long delta = d.getExperience() - old;
    final String stat = delta >= 0 ? "earned" : "lost";
    final long previous = Math.max(0, y.getLong(stat));
    final long amount = Math.abs(delta);
    y.set(stat, previous + Math.min(amount, Long.MAX_VALUE - previous));
    final List<String> history = y.getStringList("history");
    history.add(
        System.currentTimeMillis()
            + " | "
            + source.replace("\n", " ")
            + " | "
            + delta
            + " | "
            + d.getExperience());
    final int limit = Math.max(0, Math.min(1000, config().getInt("progression.history-limit", 50)));
    while (history.size() > limit) history.remove(0);
    y.set("history", history);
    if (delta > 0 && source.startsWith("MONSTER:")) {
      final String key = "monsters." + source.substring(8);
      final long before = Math.max(0, y.getLong(key));
      y.set(key, before + Math.min(delta, Long.MAX_VALUE - before));
    }
    ProgressionStore.mark(id);
    final Player p = Bukkit.getPlayer(id);
    if (p != null && delta > 0 && config().getBoolean("progression.xp-actionbar", true)) {
      p.spigot()
          .sendMessage(
              net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
              net.md_5.bungee.api.chat.TextComponent.fromLegacyText(
                  msg("xp-gain", "&a+%xp% Slayer XP").replace("%xp%", Long.toString(delta))));
    }
  }

  public static void milestones(final Player p, final PlayerData d) {
    MilestoneDelivery.deliver(p, d);
  }

  public static String placeholder(final PlayerData d, final String key) {

    switch (key) {
      case "level":
        return "" + d.getLevel();
      case "xp":
        return "" + d.getExperience();
      case "xp_formatted":
        return String.format(Locale.US, "%,d", d.getExperience());
      case "xp_remaining":
        return "" + d.getRemainingExperience();
      case "xp_next_level":
        return ""
            + Progression.curve()
                .getRequiredExperience(
                    Math.min(d.getLevel() + 1, Progression.curve().getMaxLevel()));
      case "level_progress":
        return String.format(Locale.ROOT, "%.1f", Progression.progress(d));
      case "max_level":
        return "" + Progression.curve().getMaxLevel();
      case "is_max_level":
        return "" + (d.getLevel() == Progression.curve().getMaxLevel());
      case "virtual_level":
        return "" + virtualLevel(d);
      case "xp_multiplier":
        return String.format(Locale.ROOT, "%.2f", multiplier(d));
      case "progress_bar":
        final int n = (int) Math.max(0, Math.min(10, Progression.progress(d) / 10));
        return "|".repeat(n) + "-".repeat(10 - n);
      case "xp_earned":
        return "" + read(d.getPlayer()).getLong("earned");
      case "xp_lost":
        return "" + read(d.getPlayer()).getLong("lost");
      default:
        if (key.matches("monster_xp_[0-9]+")) {
          return "" + read(d.getPlayer()).getLong("monsters." + key.substring(11));
        }
        return null;
    }
  }

  private static String progressBar(final PlayerData d) {

    final double percent = Math.max(0, Math.min(100, Progression.progress(d)));
    final int filled = (int) (percent / 10);
    return ChatColor.GREEN
        + "|".repeat(filled)
        + ChatColor.DARK_GRAY
        + "|".repeat(10 - filled)
        + ChatColor.GRAY
        + String.format(Locale.ROOT, " %.1f%%", percent);
  }

  private static String datePattern() {

    final String pattern = msg("history-date-pattern", "MMM d, yyyy HH:mm");
    try {
      java.time.format.DateTimeFormatter.ofPattern(pattern);
      return pattern;
    } catch (final IllegalArgumentException e) {
      return "MMM d, yyyy HH:mm";
    }
  }

  private static String safeFormat(final String pattern, final String fallback, final long value) {

    try {
      return String.format(Locale.US, pattern, value);
    } catch (final IllegalFormatException e) {
      return String.format(Locale.US, fallback, value);
    }
  }

  private static String sourceLabel(final String source) {

    if (source.startsWith("MONSTER:")) {
      final String id = source.substring(8);
      String name = id;
      for (final me.unfear.Slayer.mobtypes.MobType mob :
          Main.inst.getMobTypeLoader().getMobTypes()) {
        if (Integer.toString(mob.getId()).equals(id)) {
          name = mob.getName();
          break;
        }
      }
      return msg("source-monster", "Monster %mob%").replace("%mob%", name);
    }
    switch (source) {
      case "GAMEPLAY":
        return msg("source-gameplay", "Gameplay");
      case "TASK_COMPLETION":
        return msg("source-task_completion", "Task completion");
      case "ADMIN":
        return msg("source-admin", "Administration");
      case "API":
        return msg("source-api", "Plugin API");
      default:
        return msg("source-unknown", "%source%").replace("%source%", source);
    }
  }

  private static List<String> historyLore(final List<String> history) {

    final List<String> lore = new ArrayList<>();
    final java.time.format.DateTimeFormatter format =
        java.time.format.DateTimeFormatter.ofPattern(datePattern(), Locale.US)
            .withZone(java.time.ZoneId.systemDefault());
    for (final String entry : history.subList(0, Math.min(5, history.size()))) {
      final String[] parts = entry.split(" \\| ", 4);
      if (parts.length != 4) continue;
      try {
        final long timestamp = Long.parseLong(parts[0]);
        final long delta = Long.parseLong(parts[2]);
        final long total = Long.parseLong(parts[3]);
        lore.add(ChatColor.GRAY + format.format(java.time.Instant.ofEpochMilli(timestamp)));
        lore.add(
            (delta >= 0 ? ChatColor.GREEN : ChatColor.RED)
                + safeFormat(msg("history-delta", "%+,d XP"), "%+,d XP", delta)
                + ChatColor.GRAY
                + msg("history-separator", " | ")
                + sourceLabel(parts[1]));
        lore.add(
            ChatColor.GRAY
                + safeFormat(msg("history-total", "Total: %,d XP"), "Total: %,d XP", total));
      } catch (final NumberFormatException | java.time.DateTimeException ignored) {
        // Skip malformed legacy entries without changing stored history.
      }
    }
    if (lore.isEmpty()) lore.add(msg("history-empty", "&7No recent XP history."));
    return lore;
  }

  private static ItemStack item(
      final Material material, final String name, final List<String> lore) {

    final ItemStack i = new ItemStack(material);
    final ItemMeta m = i.getItemMeta();
    if (m != null) {
      m.setDisplayName(name);
      m.setLore(
          lore.stream()
              .map(line -> ChatColor.RESET + line)
              .collect(java.util.stream.Collectors.toList()));
      i.setItemMeta(m);
    }
    return i;
  }

  public static void unlocks(final Player p, final PlayerData d, final int page) {

    final List<ItemStack> items = new ArrayList<>();
    for (final me.unfear.Slayer.unlock.UnlockService.Unlock u : Main.inst.getUnlocks().all()) {
      items.add(
          item(
              u.allows(p, d) ? Material.BOOK : Material.BARRIER,
              Chat.format(u.name()),
              Arrays.asList(
                  msg(
                      "unlock-category-" + u.category().toLowerCase(java.util.Locale.ROOT),
                      u.category()),
                  msg("gui-level", "&7Level: ") + u.requirement().level(),
                  msg("master-completed", "&7Completed tasks: ") + u.requirement().completed(),
                  u.allows(p, d)
                      ? msg("unlock-available", "&aAvailable")
                      : msg("unlock-locked", "&cRequirements not met."))));
    }
    final ChestGui gui = new ChestGui(6, msg("unlocks-title", "Slayer unlocks"));
    gui.setOnGlobalClick(e -> e.setCancelled(true));
    final StaticPane pane =
        new StaticPane(9, 6, com.github.stefvanschie.inventoryframework.pane.Pane.Priority.NORMAL);
    for (int i = page * 45; i < Math.min(items.size(), (page + 1) * 45); i++) {
      final int slot = i - page * 45;
      pane.addItem(new GuiItem(items.get(i)), slot % 9, slot / 9);
    }
    if (page > 0) {
      pane.addItem(
          new GuiItem(
              item(Material.ARROW, msg("previous", "Previous"), Collections.emptyList()),
              e -> unlocks(p, d, page - 1)),
          0,
          5);
    }
    if ((page + 1) * 45 < items.size()) {
      pane.addItem(
          new GuiItem(
              item(Material.ARROW, msg("next", "Next"), Collections.emptyList()),
              e -> unlocks(p, d, page + 1)),
          8,
          5);
    }
    pane.addItem(
        new GuiItem(
            item(Material.ARROW, msg("gui-back", "Back"), Collections.emptyList()),
            e -> menu(p, d)),
        4,
        5);
    gui.addPane(Slot.fromXY(0, 0), pane);
    gui.show(p);
  }

  public static void menu(final Player p, final PlayerData d) {

    final ChestGui gui = new ChestGui(3, msg("gui-title", "Slayer Progression"));
    gui.setOnGlobalClick(e -> e.setCancelled(true));
    final StaticPane pane =
        new StaticPane(9, 3, com.github.stefvanschie.inventoryframework.pane.Pane.Priority.NORMAL);
    pane.addItem(
        new GuiItem(
            item(
                Material.BOOK,
                msg("gui-profile", "&6Slayer progression"),
                Arrays.asList(
                    msg("gui-level", "&7Level: ") + d.getLevel(),
                    msg("gui-xp", "&7XP: ") + d.getExperience(),
                    msg("gui-remaining", "&7Remaining: ") + d.getRemainingExperience(),
                    progressBar(d),
                    msg("gui-virtual", "&7Virtual level: ") + virtualLevel(d)))),
        4,
        0);
    pane.addItem(
        new GuiItem(
            item(
                Material.GOLD_INGOT,
                msg("gui-rewards", "&6Claim milestones"),
                Collections.emptyList()),
            e -> {
              milestones(p, d);
              menu(p, d);
            }),
        2,
        1);
    final List<String> history = read(d.getPlayer()).getStringList("history");
    Collections.reverse(history);
    pane.addItem(
        new GuiItem(
            item(Material.PAPER, msg("gui-history", "&6Recent XP history"), historyLore(history))),
        4,
        1);
    pane.addItem(
        new GuiItem(
            item(
                Material.EXPERIENCE_BOTTLE,
                msg("gui-boost", "&6XP multiplier"),
                Collections.singletonList(
                    msg("gui-multiplier-value", "%multiplier%x")
                        .replace("%multiplier%", placeholder(d, "xp_multiplier"))))),
        6,
        1);
    pane.addItem(
        new GuiItem(
            item(Material.ARROW, msg("gui-back", "&7Back"), Collections.emptyList()),
            e -> me.unfear.Slayer.menus.SlayerMenu.create(p, d).show(p)),
        4,
        2);
    pane.addItem(
        new GuiItem(
            item(Material.COMPASS, msg("unlocks-title", "Slayer unlocks"), Collections.emptyList()),
            e -> unlocks(p, d, 0)),
        7,
        2);
    gui.addPane(Slot.fromXY(0, 0), pane);
    gui.show(p);
  }
}
