package me.unfear.Slayer.united;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.unfear.Slayer.Main;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * Coordinates shared assignments, party locks, kill credit, and persistent assignment state.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class CooperativeService implements CommandExecutor {

  private final Main plugin;
  private final Path file;
  private final Map<UUID, CooperativeAssignment> assignments = new HashMap<>();
  private boolean available;

  public CooperativeService(final Main plugin) {

    this.plugin = plugin;
    file = plugin.getDataFolder().toPath().resolve("cooperative.yml");
    try {
      if (Files.exists(file)) {
        final var y = new YamlConfiguration();
        y.load(file.toFile());
        if (y.getInt("schema") != 1) throw new IllegalStateException("Invalid schema");
        final var root = y.getConfigurationSection("assignments");
        if (root != null) {
          for (final String key : root.getKeys(false)) {
            final var s = root.getConfigurationSection(key);
            final UUID party = UUID.fromString(key);
            final Set<UUID> members = new HashSet<>();
            for (final String m : s.getStringList("members")) members.add(UUID.fromString(m));
            final var a =
                new CooperativeAssignment(
                    UUID.fromString(s.getString("id")),
                    party,
                    members,
                    s.getInt("task"),
                    s.getInt("mob"),
                    s.getInt("required"),
                    s.getInt("kills"));
            final var p =
                plugin.getParties().parties().stream()
                    .filter(v -> v.id().equals(party))
                    .findFirst()
                    .orElseThrow();
            if (!p.members().equals(members) || !plugin.getParties().lock(party, a.id())) {
              throw new IllegalStateException("Cannot restore assignment lock");
            }
            assignments.put(party, a);
          }
        }
      }
      available = true;
    } catch (final Exception e) {
      plugin.getLogger().severe("Cooperative recovery failed: " + e.getMessage());
    }
  }

  private void save() throws Exception {

    final var y = new YamlConfiguration();
    y.set("schema", 1);
    for (final var a : assignments.values()) {
      final String k = "assignments." + a.party() + ".";
      y.set(k + "id", a.id().toString());
      y.set(k + "members", a.members().stream().map(UUID::toString).toList());
      y.set(k + "task", a.task());
      y.set(k + "mob", a.mob());
      y.set(k + "required", a.required());
      y.set(k + "kills", a.kills());
    }
    final Path temp = Files.createTempFile(file.getParent(), "cooperative-", ".tmp");
    try {
      y.save(temp.toFile());
      try (final var channel = java.nio.channels.FileChannel.open(temp, StandardOpenOption.WRITE)) {
        channel.force(true);
      }
      Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temp);
    }
  }

  private void tell(final Player p, final String key, final String fallback) {
    p.sendMessage(me.unfear.Slayer.Language.message("coop-" + key, fallback));
  }

  /**
   * Attempts to credit a matching kill to the player’s shared assignment.
   *
   * @param p credited player
   * @param mob monster type identifier
   */
  public void credit(final Player p, final int mob) {

    if (!available) return;
    final var party = plugin.getParties().party(p.getUniqueId());
    if (party == null) return;
    final var a = assignments.get(party.id());
    if (a == null) return;
    final var next = a.credit(p.getUniqueId(), mob);
    if (next == a) return;
    assignments.put(party.id(), next);
    try {
      save();
    } catch (final Exception e) {
      assignments.put(party.id(), a);
      plugin.getLogger().warning("Cooperative save failed: " + e.getMessage());
      return;
    }
    if (next.kills() == next.required()) {
      for (final UUID id : next.members()) {
        final Player member = Bukkit.getPlayer(id);
        if (member != null) {
          tell(member, "complete", "&aShared objective complete. Leader may close it.");
        }
      }
    }
  }

  public boolean onCommand(
      final CommandSender sender, final Command cmd, final String label, final String[] args) {

    if (!(sender instanceof final Player p) || !p.hasPermission("slayer.party")) return true;
    if (!available) {
      tell(p, "unavailable", "&cCooperative storage unavailable.");
      return true;
    }
    final var party = plugin.getParties().party(p.getUniqueId());
    if (party == null) {
      tell(p, "no-party", "&cJoin a party first.");
      return true;
    }
    final var a = assignments.get(party.id());
    final String action = args.length == 0 ? "status" : args[0];
    if (action.equals("status")) {
      if (a == null) {
        tell(p, "none", "&7No shared objective.");
      } else {
        p.sendMessage(
            me.unfear.Slayer.Language.message(
                    "COOPERATIVE_ASSIGNMENTS.STATUS", "&aTask %task%: %kills%/%required%")
                .replace("%task%", String.valueOf(a.task()))
                .replace("%kills%", String.valueOf(a.kills()))
                .replace("%required%", String.valueOf(a.required())));
      }
      return true;
    }
    if (!party.leader().equals(p.getUniqueId())) {
      tell(p, "leader", "&cOnly the leader may do this.");
      return true;
    }
    try {
      if (action.equals("start") && args.length == 2 && a == null) {
        final int task = Integer.parseInt(args[1]);
        final var t =
            plugin.getSlayerLoader().getSlayerTasks().stream()
                .filter(v -> v.getId() == task)
                .findFirst()
                .orElseThrow();
        if (!party.ready().containsAll(party.members())) throw new IllegalStateException();
        for (final UUID id : party.members()) {
          final Player m = Bukkit.getPlayer(id);
          if (m == null
              || !plugin
                  .getUnlocks()
                  .allows("slayer:task/" + task, m, plugin.getSlayerLoader().getPlayerData(id))) {
            throw new IllegalStateException();
          }
        }
        final var next =
            new CooperativeAssignment(
                UUID.randomUUID(),
                party.id(),
                party.members(),
                task,
                t.getMobType().getId(),
                CooperativeAssignment.scaled(t.getKills(), party.members().size()),
                0);
        if (!plugin.getParties().lock(party.id(), next.id())) throw new IllegalStateException();
        assignments.put(party.id(), next);
        try {
          save();
        } catch (final Exception e) {
          assignments.remove(party.id());
          plugin.getParties().unlock(party.id(), next.id());
          throw e;
        }
        tell(p, "started", "&aShared objective started.");
      } else if (a != null
          && (action.equals("abandon") || (action.equals("close") && a.kills() == a.required()))) {
        assignments.remove(party.id());
        try {
          save();
        } catch (final Exception e) {
          assignments.put(party.id(), a);
          throw e;
        }
        plugin.getParties().unlock(party.id(), a.id());
        tell(p, "closed", "&aShared objective closed.");
      } else {
        tell(p, "usage", "&7/slayercoop start <task-id> | status | abandon | close");
      }
    } catch (final Exception e) {
      tell(
          p,
          "failed",
          "&cCannot change shared objective. Check readiness, eligibility and storage.");
    }
    return true;
  }
}
