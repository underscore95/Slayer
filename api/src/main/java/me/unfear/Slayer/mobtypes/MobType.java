package me.unfear.Slayer.mobtypes;

import org.bukkit.Material;
import org.bukkit.entity.Entity;

/**
 * Defines a configured monster type and its entity matching contract.
 *
 * @author creatorfromhell
 */
public abstract class MobType {

  private final int id;
  private final String name;
  private final Material material;

  public MobType(final int id, final String name, final Material material) {

    this.id = id;
    this.name = name;
    this.material = material;
  }

  /**
   * Returns the name.
   *
   * @return name
   */
  public String getName() {

    return name;
  }

  /**
   * Returns the id.
   *
   * @return id
   */
  public int getId() {

    return id;
  }

  /**
   * Returns the material.
   *
   * @return material
   */
  public Material getMaterial() {

    return this.material;
  }

  /**
   * Tests whether the entity matches this configured monster type.
   *
   * @param entity candidate entity
   * @return whether the entity matches
   */
  public abstract boolean isThis(Entity entity);
}
