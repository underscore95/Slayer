package me.unfear.Slayer.npc;

import java.util.Optional;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Identifies vanilla entities using their persistent UUIDs.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class EntityNpcProvider implements NpcProvider {

  public String id() {

    return "entity";
  }

  public Optional<String> identify(final Player p, final Entity e) {

    return Optional.of(e.getUniqueId().toString());
  }
}
