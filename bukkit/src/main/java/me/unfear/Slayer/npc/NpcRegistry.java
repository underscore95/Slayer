package me.unfear.Slayer.npc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.Progression;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;

/**
 * Registers NPC adapters and resolves configured master bindings during player interactions.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class NpcRegistry implements Listener {

  private final Map<String, Entry> providers = new LinkedHashMap<>();

  public void register(final Plugin owner, final NpcProvider provider) {

    if (!provider.id().matches("[a-z0-9_-]+")
        || providers.putIfAbsent(provider.id(), new Entry(owner, provider)) != null) {
      throw new IllegalArgumentException("Invalid or duplicate NPC provider");
    }
  }

  public void unregister(final Plugin owner, final String id) {
    providers.computeIfPresent(id, (k, v) -> v.owner() == owner ? null : v);
  }

  public List<String> providerIds() {
    return List.copyOf(providers.keySet());
  }

  public boolean bind(final String provider, final String npc, final String master) {

    if (!providers.containsKey(provider)
        || !npc.matches("[A-Za-z0-9_:-]+")
        || Main.inst.getMasters().get(master) == null) {
      return false;
    }
    Main.inst.getConfig().set("npc-bindings." + provider + "." + npc, master);
    Main.inst.saveConfig();
    return true;
  }

  public boolean unbind(final String provider, final String npc) {

    if (!provider.matches("[a-z0-9_-]+") || !npc.matches("[A-Za-z0-9_:-]+")) return false;
    final String path = "npc-bindings." + provider + "." + npc;
    if (!Main.inst.getConfig().contains(path)) return false;
    Main.inst.getConfig().set(path, null);
    Main.inst.saveConfig();
    return true;
  }

  public boolean interact(final Player p, final String provider, final String npc) {

    if (!providers.containsKey(provider)) return false;
    final String master = Main.inst.getConfig().getString("npc-bindings." + provider + "." + npc);
    if (master == null) return false;
    if (!p.hasPermission("slayer.open")) return false;
    for (final String line : Main.inst.getConfig().getStringList("npc-dialogue." + master)) {
      p.sendMessage(me.unfear.Slayer.Chat.format(line.replace("%player%", p.getName())));
    }
    Main.inst.getMasters().assign(p, Progression.data(p.getUniqueId()), master);
    return true;
  }

  @EventHandler(ignoreCancelled = true)
  public void click(final PlayerInteractEntityEvent e) {

    if (e.getHand() != EquipmentSlot.HAND) return;
    for (final Entry entry : List.copyOf(providers.values())) {
      try {
        final Optional<String> id = entry.provider().identify(e.getPlayer(), e.getRightClicked());
        if (id.isPresent() && interact(e.getPlayer(), entry.provider().id(), id.get())) {
          e.setCancelled(true);
          return;
        }
      } catch (final RuntimeException ex) {
        Main.inst
            .getLogger()
            .warning("NPC provider failed: " + entry.provider().id() + ": " + ex.getMessage());
      }
    }
  }

  @EventHandler
  public void disabled(final PluginDisableEvent e) {
    providers.values().removeIf(v -> v.owner() == e.getPlugin());
  }

  private record Entry(Plugin owner, NpcProvider provider) {}
}
