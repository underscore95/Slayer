package me.unfear.Slayer;

import me.unfear.Slayer.mobtypes.MobType;

import java.util.ArrayList;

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

  public SlayerTask(final int id, final MobType mobType, final int kills, final String name, final ArrayList<String> description, final int reward) {

    super();
    this.id = id;
    this.mobType = mobType;
    this.kills = kills;
    this.name = name;
    this.description = description;
    this.reward = reward;
  }

  public void configureExperience(final int requiredLevel, final long experiencePerKill, final long completionExperience) {

    if(requiredLevel < 1 || experiencePerKill < 0 || completionExperience < 0) {
      throw new IllegalArgumentException("Invalid task progression: " + id);
    }
    this.requiredLevel = requiredLevel;
    this.experiencePerKill = experiencePerKill;
    this.completionExperience = completionExperience;
  }

  public int getRequiredLevel() { return requiredLevel; }

  public long getExperiencePerKill() { return experiencePerKill; }

  public long getCompletionExperience() { return completionExperience; }

  public int getId() {

    return id;
  }

  public MobType getMobType() {

    return mobType;
  }

  public int getKills() {

    return kills;
  }

  public String getName() {

    return name;
  }

  public ArrayList<String> getDescription() {

    return description;
  }

  public int getReward() {

    return reward;
  }
}
