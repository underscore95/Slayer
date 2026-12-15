package me.unfear.Slayer.mobtypes.mythic;

import io.lumine.mythic.core.mobs.ActiveMob;
import io.lumine.mythic.core.mobs.MobExecutor;
import me.unfear.Slayer.mobtypes.MobType;
import org.bukkit.Material;
import org.bukkit.entity.Entity;

/**
 * Matches entities using a configured MythicMobs identity.
 *
 * @author creatorfromhell
 */
public class MythicMobType extends MobType {

  private final String mythicMobName;

  public MythicMobType(
      final int id, final String name, final Material material, final String mythicMobName) {

    super(id, name, material);
    this.mythicMobName = mythicMobName;
  }

  @Override
  public boolean isThis(final Entity entity) {

    if (MythicMobsLoader.mythicMobs == null) return false;
    final MobExecutor mobManager = MythicMobsLoader.mythicMobs.getMobManager();
    final ActiveMob mob = mobManager.getMythicMobInstance(entity);
    return mob != null && mob.getType().getInternalName().equalsIgnoreCase(mythicMobName);
  }
}
