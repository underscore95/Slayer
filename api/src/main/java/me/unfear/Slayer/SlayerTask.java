package me.unfear.Slayer;

import java.util.ArrayList;
import me.unfear.Slayer.mobtypes.MobType;

/**
 * Defines a monster objective, kill requirement, point reward, and progression settings.
 *
 * @author creatorfromhell
 */
public class SlayerTask {

  private final int id;
  private final MobType mobType;
  private final int kills;
  private final String name;
  private final ArrayList<String> description;
  private final int reward;
  private int requiredLevel = 1;
  private long experiencePerKill = 25;
  private long completionExperience;

  public SlayerTask(
      final int id,
      final MobType mobType,
      final int kills,
      final String name,
      final ArrayList<String> description,
      final int reward) {

    super();
    this.id = id;
    this.mobType = mobType;
    this.kills = kills;
    this.name = name;
    this.description = description;
    this.reward = reward;
  }

  /**
   * Sets the progression requirements and experience rewards for this task.
   *
   * @param requiredLevel minimum Slayer level
   * @param experiencePerKill experience per eligible kill
   * @param completionExperience experience awarded on completion
   * @throws IllegalArgumentException if the level or reward values are invalid
   */
  public void configureExperience(
      final int requiredLevel, final long experiencePerKill, final long completionExperience) {

    if (requiredLevel < 1 || experiencePerKill < 0 || completionExperience < 0) {
      throw new IllegalArgumentException("Invalid task progression: " + id);
    }
    this.requiredLevel = requiredLevel;
    this.experiencePerKill = experiencePerKill;
    this.completionExperience = completionExperience;
  }

  /**
   * Returns the required level.
   *
   * @return required level
   */
  public int getRequiredLevel() {
    return requiredLevel;
  }

  /**
   * Returns the experience per kill.
   *
   * @return experience per kill
   */
  public long getExperiencePerKill() {
    return experiencePerKill;
  }

  /**
   * Returns the completion experience.
   *
   * @return completion experience
   */
  public long getCompletionExperience() {
    return completionExperience;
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
   * Returns the mob type.
   *
   * @return mob type
   */
  public MobType getMobType() {

    return mobType;
  }

  /**
   * Returns the kills.
   *
   * @return kills
   */
  public int getKills() {

    return kills;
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
   * Returns the description.
   *
   * @return description
   */
  public ArrayList<String> getDescription() {

    return description;
  }

  /**
   * Returns the reward.
   *
   * @return reward
   */
  public int getReward() {

    return reward;
  }
}
