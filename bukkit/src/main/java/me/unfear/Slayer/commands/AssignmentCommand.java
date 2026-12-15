package me.unfear.Slayer.commands;

import java.util.Locale;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.Progression;
import me.unfear.Slayer.assignment.AssignmentMenu;
import me.unfear.Slayer.assignment.AssignmentProfile;
import me.unfear.Slayer.assignment.AssignmentService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Handles assignment management commands.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class AssignmentCommand implements CommandExecutor {

  private void msg(final Player p, final String key, final String fallback) {
    p.sendMessage(me.unfear.Slayer.Language.message("assignment-" + key, fallback));
  }

  public boolean onCommand(
      final CommandSender sender, final Command command, final String label, final String[] args) {

    if (!(sender instanceof final Player p)) return true;
    final PlayerData d = Progression.data(p.getUniqueId());
    final AssignmentProfile a = d.assignmentProfile;
    final String op = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
    if (op.equals("menu")) {
      AssignmentMenu.open(p, 0);
      return true;
    }
    if (op.equals("info")) {
      msg(p, "info", "&7Streak / best / block slots:");
      p.sendMessage(
          a.streak
              + " / "
              + a.longest
              + " / "
              + a.blocked.size()
              + " / "
              + AssignmentService.slots(d));
      msg(
          p,
          "usage",
          "&7/slayerassignment <skip|block|unblock|prefer|unprefer|extend|reputation> [task ID]");
      return true;
    }
    if (op.equals("reputation")) {
      a.reputation.forEach((k, v) -> p.sendMessage(k + ": " + v));
      return true;
    }
    if (op.equals("skip")) {
      result(p, AssignmentService.cancel(d, true));
      return true;
    }
    if (op.equals("extend")) {
      final int cost = AssignmentService.setting("extend-cost", 50);
      final int extra = AssignmentService.setting("extend-kills", 10);
      if (d.getCurrentTask() == null
          || d.completedCurrentTask()
          || a.extended
          || extra == 0
          || d.getPoints() < cost
          || d.getCurrentTask().getKills() > Integer.MAX_VALUE - extra) {
        result(p, false);
        return true;
      }
      final var original = d.getAssignment();
      if (!AssignmentService.before(d, "EXTEND", d.getCurrentTask().getId(), d.getMasterId())
          || d.getAssignment() != original
          || d.completedCurrentTask()
          || a.extended
          || d.getPoints() < cost) {
        result(p, false);
        return true;
      }
      d.extendAssignment(extra);
      a.extended = true;
      d.setPoints(d.getPoints() - cost);
      d.save();
      AssignmentService.event(d, "EXTENDED", d.getCurrentTask().getId(), d.getMasterId());
      result(p, true);
      return true;
    }
    if (args.length != 2) {
      result(p, false);
      return true;
    }
    final int id;
    try {
      id = Integer.parseInt(args[1]);
    } catch (final NumberFormatException ex) {
      result(p, false);
      return true;
    }
    if (op.equals("unblock") || op.equals("unprefer")) {
      final boolean changed = (op.equals("unblock") ? a.blocked : a.preferred).remove(id);
      if (changed) d.save();
      result(p, changed);
      return true;
    }
    if (!op.equals("block") && !op.equals("prefer")) {
      result(p, false);
      return true;
    }
    if (Main.inst.getSlayerLoader().getSlayerTasks().stream().noneMatch(t -> t.getId() == id)) {
      result(p, false);
      return true;
    }
    final boolean block = op.equals("block");
    final int cost =
        AssignmentService.setting(block ? "block-cost" : "prefer-cost", block ? 100 : 75);
    if (d.getPoints() < cost
        || a.blocked.contains(id)
        || a.preferred.contains(id)
        || (block && a.blocked.size() >= AssignmentService.slots(d))) {
      result(p, false);
      return true;
    }
    (block ? a.blocked : a.preferred).add(id);
    d.setPoints(d.getPoints() - cost);
    d.save();
    result(p, true);
    return true;
  }

  private void result(final Player p, final boolean ok) {

    if (ok) {
      msg(p, "success", "&aAssignment updated.");
    } else {
      msg(p, "failed", "&cAction unavailable. Check task status, points and limits.");
    }
  }
}
