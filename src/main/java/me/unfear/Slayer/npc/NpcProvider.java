package me.unfear.Slayer.npc;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Optional;

/**
 * Adapter for an NPC system. Return a stable provider-specific ID only for recognized NPCs.
 */
public interface NpcProvider {

  String id();

  Optional<String> identify(Player player, Entity entity);
}
