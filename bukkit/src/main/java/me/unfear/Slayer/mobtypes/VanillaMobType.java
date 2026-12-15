package me.unfear.Slayer.mobtypes;

import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

/**
 * Matches entities using a configured Bukkit entity type.
 *
 * @author creatorfromhell
 */
public class VanillaMobType extends MobType {

  private final EntityType entityType;

  public VanillaMobType(
      final int id, final String name, final Material material, final EntityType entityType) {

    super(id, name, material);
    this.entityType = entityType;
  }

  /**
   * Returns the entity type.
   *
   * @return entity type
   */
  public EntityType getEntityType() {

    return entityType;
  }

  @Override
  public boolean isThis(final Entity entity) {

    return entity != null && entity.getType() == this.getEntityType();
  }
}
