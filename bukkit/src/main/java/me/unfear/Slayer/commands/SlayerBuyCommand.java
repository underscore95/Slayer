package me.unfear.Slayer.commands;

import me.unfear.Slayer.Language;
import me.unfear.Slayer.Main;
import me.unfear.Slayer.PlayerData;
import me.unfear.Slayer.ShopItem;
import me.unfear.Slayer.SlayerLoader;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Handles Slayer shop purchase requests.
 *
 * @author creatorfromhell
 */
public class SlayerBuyCommand implements CommandExecutor {

  private final Language language;
  private final SlayerLoader slayerLoader;

  public SlayerBuyCommand(final Language language, final SlayerLoader slayerLoader) {

    this.language = language;
    this.slayerLoader = slayerLoader;
  }

  @Override
  public boolean onCommand(
      @NotNull final CommandSender sender,
      @NotNull final Command command,
      @NotNull final String label,
      @NotNull final String[] args) {

    final Player player = PlayerArg.get(sender, args, 1, "slayer.buy.others");
    if (player == null) return true;

    if (args.length < 1) {
      sender.sendMessage(language.shopUsage());
      return true;
    }

    final int id;
    try {
      id = Integer.parseInt(args[0]);
    } catch (final NumberFormatException e) {
      sender.sendMessage(language.shopUsage());
      return true;
    }

    final ShopItem shopItem = slayerLoader.getShopItem(id);
    if (shopItem == null) {
      sender.sendMessage(language.invalidShopItem());
      return true;
    }

    final PlayerData data = Main.inst.getSlayerLoader().getPlayerData(player.getUniqueId());

    if (!Main.inst.getUnlocks().allows("slayer:shop/" + id, player, data)) {
      sender.sendMessage(
          me.unfear.Slayer.Progression.message("unlock-locked", "&cRequirements not met."));
      return true;
    }
    // can player buy more of this item?
    if (data.getShopItemsPurchased().getOrDefault(shopItem.id(), 0) >= shopItem.purchases()
        && shopItem.purchases() != -1) {
      sender.sendMessage(language.shopOutOfStock());
      return true;
    }
    // can player afford this item?
    if (data.getPoints() < shopItem.cost()) {
      sender.sendMessage(language.tooExpensive());
      return true;
    }

    // player is able to buy it, so buy it
    data.setPoints(data.getPoints() - shopItem.cost());
    data.getShopItemsPurchased()
        .put(shopItem.id(), data.getShopItemsPurchased().getOrDefault(shopItem.id(), 0) + 1);
    data.save();
    for (final String cmd : shopItem.commands()) {
      Bukkit.getServer()
          .dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", player.getName()));
    }

    sender.sendMessage(Main.inst.getLanguage().transactionComplete(shopItem.cost()));
    return true;
  }
}
