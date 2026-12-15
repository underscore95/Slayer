package me.unfear.Slayer.npc;

import java.util.Optional;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Identifies NPCs using stable provider-specific identifiers. Implementations return an empty
 * result for unrecognized entities.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public interface NpcProvider {

  /**
   * Returns the stable registry identifier for this adapter.
   *
   * @return provider identifier
   */
  String id();

  /**
   * Resolves an entity to its provider-specific NPC identifier.
   *
   * @param player interacting player
   * @param entity interacted entity
   * @return NPC identifier, or an empty result for an unrecognized entity
   */
  Optional<String> identify(Player player, Entity entity);
}
