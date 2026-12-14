package me.unfear.Slayer.assignment;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class AssignmentProfile {

  public final Set<Integer> blocked = new HashSet<>(), preferred = new HashSet<>();
  public final Map<String, Integer> reputation = new HashMap<>();
  public int streak, longest;
  public boolean extended;

  public void read(final ConfigurationSection c) {

    streak = Math.max(0, c.getInt("assignment-profile.streak"));
    longest = Math.max(streak, c.getInt("assignment-profile.longest"));
    extended = c.getBoolean("assignment-profile.extended");
    blocked.addAll(c.getIntegerList("assignment-profile.blocked"));
    preferred.addAll(c.getIntegerList("assignment-profile.preferred"));
    final ConfigurationSection rep = c.getConfigurationSection("assignment-profile.reputation");
    if(rep != null) {
      for(final String id : rep.getKeys(false)) reputation.put(id, Math.max(0, rep.getInt(id)));
    }
  }

  public void write(final ConfigurationSection c) {

    c.set("assignment-profile.streak", streak);
    c.set("assignment-profile.longest", longest);
    c.set("assignment-profile.extended", extended);
    c.set("assignment-profile.blocked", new ArrayList<>(blocked));
    c.set("assignment-profile.preferred", new ArrayList<>(preferred));
    c.set("assignment-profile.reputation", reputation);
  }
}
