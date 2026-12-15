package me.unfear.Slayer.npc;

import java.util.Optional;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Adapts Citizens NPC identities to Slayer's NPC binding system.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class CitizensNpcProvider implements NpcProvider {

  public String id() {
    return "citizens";
  }

  public Optional<String> identify(final Player p, final Entity e) {

    try {
      final Class<?> api = Class.forName("net.citizensnpcs.api.CitizensAPI");
      final Object registry = api.getMethod("getNPCRegistry").invoke(null);
      final Class<?> registryType = Class.forName("net.citizensnpcs.api.npc.NPCRegistry");
      final Object npc = registryType.getMethod("getNPC", Entity.class).invoke(registry, e);
      if (npc == null) return Optional.empty();
      return Optional.of(
          String.valueOf(
              Class.forName("net.citizensnpcs.api.npc.NPC").getMethod("getId").invoke(npc)));
    } catch (final ReflectiveOperationException ex) {
      throw new IllegalStateException(ex);
    }
  }
}
