package me.unfear.Slayer.placeholderapi;

import java.util.logging.Logger;
import org.bukkit.plugin.PluginDescriptionFile;

/**
 * Registers the Slayer PlaceholderAPI integration.
 *
 * @author creatorfromhell
 */
public class PlaceholderHook {

  public void hook(final PluginDescriptionFile pluginDescriptionFile, final Logger logger) {

    final SlayerPlaceholderExpansion expansion =
        new SlayerPlaceholderExpansion(pluginDescriptionFile);
    expansion.register();
    logger.info("Hooked into PlaceholderAPI!");
  }
}
