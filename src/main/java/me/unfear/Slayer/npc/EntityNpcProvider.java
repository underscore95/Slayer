package me.unfear.Slayer.npc;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Optional;

public final class EntityNpcProvider implements NpcProvider {

  public String id() {

    return "entity";
  }

  public Optional<String> identify(final Player p, final Entity e) {

    return Optional.of(e.getUniqueId().toString());
  }
}
