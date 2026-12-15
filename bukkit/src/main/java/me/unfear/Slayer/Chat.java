package me.unfear.Slayer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.ChatColor;

/**
 * Formats and sends chat messages using Bukkit color codes.
 *
 * @author creatorfromhell
 */
public class Chat {

  public static String format(String string) {

    string = string.replace("&#", "#");
    final Pattern pattern = Pattern.compile("#[a-fA-F0-9]{6}");
    for (Matcher matcher = pattern.matcher(string);
        matcher.find();
        matcher = pattern.matcher(string)) {
      final String color = string.substring(matcher.start(), matcher.end());
      string = string.replace(color, net.md_5.bungee.api.ChatColor.of(color) + "");
    }
    string = ChatColor.translateAlternateColorCodes('&', string); // Translates any & codes too
    return string;
  }
}
