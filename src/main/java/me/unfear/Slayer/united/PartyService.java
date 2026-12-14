package me.unfear.Slayer.united;

import me.unfear.Slayer.Main;
import me.unfear.Slayer.Progression;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class PartyService implements CommandExecutor, org.bukkit.event.Listener {

  private final Main plugin;
  private final PartyRegistry registry = new PartyRegistry();
  private final Map<InviteKey, Invite> invites = new HashMap<>();
  private final File file;
  private final Map<UUID, UUID> locks = new HashMap<>();
  private boolean loaded, friendlyFire = true;
  private int maxLevelDifference;
  private boolean enabled;
  private boolean mutating;
  private int limit = 5, expiry = 120;
  public PartyService(Main plugin) {

    this.plugin = plugin;
    file = new File(plugin.getDataFolder(), "party-data.yml");
    try {
      File config = new File(plugin.getDataFolder(), "parties.yml");
      if(!config.exists()) plugin.saveResource("parties.yml", false);
      YamlConfiguration settings = new YamlConfiguration();
      settings.load(config);
      limit = Math.max(2, Math.min(50, settings.getInt("maximum-size", 5)));
      expiry = Math.max(10, Math.min(3600, settings.getInt("invitation-seconds", 120)));
      if(file.exists()) {
        YamlConfiguration data = new YamlConfiguration();
        data.load(file);
        if(data.getInt("schema", 0) != 1) {
          throw new IllegalArgumentException("Unsupported party schema");
        }
        List<PartyRegistry.Party> loaded = new ArrayList<>();
        var root = data.getConfigurationSection("parties");
        if(root != null) {
          for(String id : root.getKeys(false)) {
            var p = Objects.requireNonNull(root.getConfigurationSection(id));
            Set<UUID> members = new LinkedHashSet<>();
            for(String m : p.getStringList("members")) members.add(UUID.fromString(m));
            loaded.add(new PartyRegistry.Party(UUID.fromString(id), UUID.fromString(p.getString("leader")), members, p.getBoolean("public"), Set.of()));
          }
        }
        registry.replace(loaded);
      }
      loaded = true;
      applySettings(settings);
    } catch(Exception e) { plugin.getLogger().severe("Party storage unavailable: " + e); }
  }

  /**
   * Acquire a transient membership lock using an activity UUID. Restore after restart before
   * accepting commands.
   */
  public boolean lock(UUID partyId, UUID activity) {

    requireThread();
    Objects.requireNonNull(activity);
    if(mutating || !enabled || registry.all().stream().noneMatch(p->p.id().equals(partyId))) {
      return false;
    }
    return locks.putIfAbsent(partyId, activity) == null || activity.equals(locks.get(partyId));
  }

  public boolean unlock(UUID partyId, UUID activity) {
    requireThread();
    return !mutating && locks.remove(partyId, Objects.requireNonNull(activity));
  }

  public boolean locked(UUID partyId) {
    requireThread();
    return locks.containsKey(partyId);
  }

  private void requireUnlocked(PartyRegistry.Party party) {

    if(party != null && locked(party.id())) throw new IllegalArgumentException("Party locked");
  }

  private void applySettings(YamlConfiguration settings) {

    limit = Math.max(2, Math.min(50, settings.getInt("maximum-size", 5)));
    expiry = Math.max(10, Math.min(3600, settings.getInt("invitation-seconds", 120)));
    maxLevelDifference = Math.max(0, settings.getInt("maximum-level-difference", 0));
    friendlyFire = settings.getBoolean("friendly-fire", true);
    enabled = loaded && settings.getBoolean("enabled", true);
    invites.clear();
  }

  public void reload() {

    if(mutating) throw new IllegalStateException("Party action in progress");
    requireThread();
    try {
      YamlConfiguration settings = new YamlConfiguration();
      settings.load(new File(plugin.getDataFolder(), "parties.yml"));
      applySettings(settings);
    } catch(Exception e) { plugin.getLogger().warning("Party reload rejected: " + e); }
  }

  private void join(PartyRegistry.Party party, UUID member) {

    requireUnlocked(party);
    if(maxLevelDifference > 0) {
      int level = plugin.getSlayerLoader().getPlayerData(member).getLevel();
      for(UUID other : party.members()) {
        if(Bukkit.getPlayer(other) == null) {
          throw new IllegalArgumentException("All members must be online for level checks");
        }
        if(Math.abs((long)level - plugin.getSlayerLoader().getPlayerData(other).getLevel()) > maxLevelDifference) {
          throw new IllegalArgumentException("Level difference exceeded");
        }
      }
    }
    registry.join(party, member, limit);
  }

  @org.bukkit.event.EventHandler(ignoreCancelled = true)
  public void damage(org.bukkit.event.entity.EntityDamageByEntityEvent event) {

    if(!enabled || friendlyFire || !(event.getEntity() instanceof Player victim)) return;
    Object attacker = event.getDamager();
    if(attacker instanceof org.bukkit.entity.Projectile projectile) {
      attacker = projectile.getShooter();
    }
    if(attacker instanceof Player player && !player.equals(victim)) {
      var party = registry.of(player.getUniqueId());
      if(party != null && party.members().contains(victim.getUniqueId())) event.setCancelled(true);
    }
  }

  @org.bukkit.event.EventHandler
  public void quit(org.bukkit.event.player.PlayerQuitEvent event) {

    UUID id = event.getPlayer().getUniqueId();
    var party = registry.of(id);
    if(party != null && party.ready().contains(id)) {
      Set<UUID> ready = new HashSet<>(party.ready());
      ready.remove(id);
      registry.put(new PartyRegistry.Party(party.id(), party.leader(), party.members(), party.open(), ready));
    }
  }

  public PartyRegistry.Party party(UUID member) {
    requireThread();
    return registry.of(member);
  }

  public List<PartyRegistry.Party> parties() {
    requireThread();
    return registry.all();
  }

  private void requireThread() {
    if(!Bukkit.isPrimaryThread()) throw new IllegalStateException("Main thread required");
  }

  private void save() throws Exception {

    YamlConfiguration data = new YamlConfiguration();
    data.set("schema", 1);
    for(var p : registry.all()) {
      String path = "parties." + p.id() + ".";
      data.set(path + "leader", p.leader().toString());
      data.set(path + "public", p.open());
      data.set(path + "members", p.members().stream().map(UUID::toString).toList());
    }
    Path tmp = Files.createTempFile(file.toPath().getParent(), "party-", ".tmp");
    try {
      data.save(tmp.toFile());
      try(var channel = java.nio.channels.FileChannel.open(tmp, StandardOpenOption.WRITE)) {
        channel.force(true);
      }
      Files.move(tmp, file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } finally { Files.deleteIfExists(tmp); }
  }

  private void tell(CommandSender p, String key, String fallback) { p.sendMessage(Progression.message("party-" + key, fallback)); }

  String name(UUID id) {
    String n = Bukkit.getOfflinePlayer(id).getName();
    return n == null? id.toString() : n;
  }

  private UUID target(String[] args) {
    if(args.length != 2) throw new IllegalArgumentException("Specify player");
    Player p = Bukkit.getPlayerExact(args[1]);
    if(p == null) throw new IllegalArgumentException("Player offline");
    return p.getUniqueId();
  }

  public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

    requireThread();
    if(!(sender instanceof Player p) || !sender.hasPermission("slayer.party")) {
      tell(sender, "denied", "&cParty access denied.");
      return true;
    }
    if(mutating) {
      tell(p, "busy", "&cParty action already in progress.");
      return true;
    }
    if(!enabled) {
      tell(p, "disabled", "&cParties unavailable.");
      return true;
    }
    UUID id = p.getUniqueId();
    var party = registry.of(id);
    String action = args.length == 0? "menu" : args[0].toLowerCase(Locale.ROOT);
    invites.values().removeIf(i->i.expires() <= System.currentTimeMillis());
    List<PartyRegistry.Party> before = registry.all();
    Map<InviteKey, Invite> oldInvites = new HashMap<>(invites);
    mutating = true;
    try {
      if(Set.of("leave", "kick", "promote", "disband", "public", "private", "invite").contains(action)) {
        requireUnlocked(party);
      }
      if(Set.of("create", "leave", "invite", "accept", "decline", "join", "kick", "promote", "public", "private", "disband", "ready").contains(action)) {
        var event = new PartyActionEvent(id, action, party, List.of(args));
        Bukkit.getPluginManager().callEvent(event);
        if(event.isCancelled()) {
          tell(p, "cancelled", "&cParty action cancelled.");
          return true;
        }
      }
      switch(action) {
        case "menu" -> {
          open(p);
          return true;
        }
        case "info" -> {
          if(party == null) {
            tell(p, "help", "&e/slayer party create|invite|accept|decline|join|leave|kick|promote|public|private|ready|browse|disband");
          } else {
            p.sendMessage(Progression.message("party-leader", "&7Leader: ") + name(party.leader()));
            for(UUID m : party.members()) {
              p.sendMessage(name(m) + (party.ready().contains(m)? Progression.message("party-ready-suffix", " &a[ready]") : ""));
            }
          }
          return true;
        }
        case "invitations" -> {
          for(var k : invites.keySet()) {
            if(k.recipient().equals(id)) p.sendMessage(name(k.leader()));
          }
          return true;
        }
        case "browse" -> {
          for(var v : registry.all()) {
            if(v.open()) {
              p.sendMessage(name(v.leader()) + " (" + v.members().size() + "/" + limit + ")");
            }
          }
          return true;
        }
        case "create" -> registry.create(id);
        case "leave" -> registry.leave(id);
        case "invite" -> {
          leader(party, id);
          UUID t = target(args);
          if(registry.of(t) != null || party.members().size() >= limit) {
            throw new IllegalArgumentException("Cannot invite");
          }
          invites.put(new InviteKey(t, id), new Invite(party.id(), id, System.currentTimeMillis() + expiry * 1000L));
          Player recipient = Bukkit.getPlayer(t);
          if(recipient != null) {
            recipient.sendMessage(Progression.message("party-invited", "&eParty invitation from %player%. /slayer party accept %player%").replace("%player%", p.getName()));
          }
          return true;
        }
        case "accept", "decline" -> {
          UUID t = knownTarget(args, invites.keySet().stream().filter(k->k.recipient().equals(id)).map(InviteKey::leader).toList());
          Invite i = invites.get(new InviteKey(id, t));
          if(i == null || !i.leader().equals(t)) {
            throw new IllegalArgumentException("No invitation");
          }
          if(action.equals("accept")) {
            var v = registry.of(t);
            if(v == null || !v.id().equals(i.party()) || !v.leader().equals(t)) {
              throw new IllegalArgumentException("Invitation expired");
            }
            join(v, id);
            invites.keySet().removeIf(k->k.recipient().equals(id));
          } else { invites.remove(new InviteKey(id, t)); }
        }
        case "join" -> {
          var v = registry.of(knownTarget(args, registry.all().stream().filter(PartyRegistry.Party::open).map(PartyRegistry.Party::leader).toList()));
          if(v == null || !v.open()) throw new IllegalArgumentException("Party not public");
          join(v, id);
          invites.keySet().removeIf(k->k.recipient().equals(id));
        }
        case "kick" -> {
          leader(party, id);
          UUID t = knownTarget(args, party.members());
          if(t.equals(id) || !party.members().contains(t)) {
            throw new IllegalArgumentException("Invalid member");
          }
          registry.leave(t);
        }
        case "promote" -> {
          leader(party, id);
          UUID t = knownTarget(args, party.members());
          registry.put(new PartyRegistry.Party(party.id(), t, party.members(), party.open(), Set.of()));
        }
        case "public", "private" -> {
          leader(party, id);
          registry.put(new PartyRegistry.Party(party.id(), id, party.members(), action.equals("public"), party.ready()));
        }
        case "disband" -> {
          leader(party, id);
          registry.remove(party.id());
        }
        case "ready" -> {
          if(party == null) throw new IllegalArgumentException("No party");
          Set<UUID> ready = new HashSet<>(party.ready());
          if(!ready.add(id)) ready.remove(id);
          registry.put(new PartyRegistry.Party(party.id(), party.leader(), party.members(), party.open(), ready));
        }
        default -> {
          tell(p, "help", "&e/slayer party create|invite|accept|decline|join|leave|kick|promote|public|private|ready|browse|disband");
          return true;
        }
      }
      if(!before.equals(registry.all()) && !action.equals("ready")) save();
    } catch(Exception e) {
      registry.replace(before);
      invites.clear();
      invites.putAll(oldInvites);
      tell(p, "failed", "&cParty action failed.");
      plugin.getLogger().fine("Party action: " + e);
      return true;
    } finally { mutating = false; }
    Bukkit.getPluginManager().callEvent(new PartyChangeEvent(id, action));
    tell(p, "success", "&aParty action completed.");
    return true;
  }

  public boolean available(Player p) { return enabled && p.hasPermission("slayer.party"); }

  public void open(Player p) {
    requireThread();
    if(available(p)) { PartyMenu.open(this, p, "home", 0); } else {
      tell(p, "denied", "&cParty access denied.");
    }
  }

  int capacity() { return limit; }

  List<UUID> invitations(UUID id) {

    requireThread();
    long now = System.currentTimeMillis();
    return invites.entrySet().stream().filter(e->e.getKey().recipient().equals(id) && e.getValue().expires() > now)
            .filter(e->{
              var v = registry.of(e.getKey().leader());
              return v != null && v.id().equals(e.getValue().party()) && v.leader().equals(e.getKey().leader());
            })
            .map(e->e.getKey().leader()).sorted().toList();
  }

  private UUID knownTarget(String[] args, Collection<UUID> candidates) {

    if(args.length != 2) throw new IllegalArgumentException("Specify player");
    List<UUID> matches = candidates.stream().filter(id->id.toString().equalsIgnoreCase(args[1]) || name(id).equalsIgnoreCase(args[1])).distinct().toList();
    if(matches.size() != 1) throw new IllegalArgumentException("Unknown or ambiguous player");
    return matches.get(0);
  }

  private void leader(PartyRegistry.Party p, UUID id) {
    if(p == null || !p.leader().equals(id)) throw new IllegalArgumentException("Leader required");
  }

  private record Invite(UUID party, UUID leader, long expires) { }

  private record InviteKey(UUID recipient, UUID leader) { }
}
