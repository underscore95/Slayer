package me.unfear.Slayer;

import java.util.UUID;
import me.unfear.Slayer.arsenal.ArsenalItemProvider;
import me.unfear.Slayer.arsenal.ArsenalModifier;
import me.unfear.Slayer.encounter.ArenaProvider;
import me.unfear.Slayer.encounter.EncounterAbility;
import me.unfear.Slayer.encounter.EncounterProvider;
import me.unfear.Slayer.npc.NpcProvider;
import me.unfear.Slayer.united.PartyRegistry;
import org.bukkit.plugin.Plugin;

/**
 * Provides access to Slayer's public integration contracts without depending on its implementation.
 *
 * <p>Obtain the service through Bukkit's services manager after Slayer has enabled. Calls must be
 * made on the server thread. The service is available only while Slayer is enabled.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public interface SlayerApi {
  /**
   * Registers an arena provider under the supplied identifier.
   */
  void registerArena(Plugin owner, String id, ArenaProvider provider);

  /**
   * Registers a custom encounter entity provider.
   */
  void registerEncounterProvider(Plugin owner, String id, EncounterProvider provider);

  /**
   * Registers a custom encounter combat ability.
   */
  void registerEncounterAbility(Plugin owner, String id, EncounterAbility ability);

  /**
   * Registers a custom equipment and component provider.
   */
  void registerItemProvider(Plugin owner, String id, ArsenalItemProvider provider);

  /**
   * Registers a combat modifier provider.
   */
  void registerModifier(Plugin owner, String id, ArsenalModifier modifier);

  /**
   * Registers an NPC identification adapter.
   */
  void registerNpcProvider(Plugin owner, NpcProvider provider);

  /**
   * Returns the player's immutable party snapshot, or null if not in a party.
   */
  PartyRegistry.Party party(UUID player);
}
