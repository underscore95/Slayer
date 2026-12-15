package me.unfear.Slayer;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Loads localized plugin messages and provides access to configured text.
 *
 * @author creatorfromhell
 */
public class Language {

  private static final Map<String, String> MSG_DEFAULTS =
      Map.ofEntries(
          Map.entry("PLAYER_OFFLINE", "&c%player% is offline."),
          Map.entry(
              "TRY_CANCEL_COMPLETED_TASK",
              "&c%player% has completed their task, so it cannot be cancelled!"),
          Map.entry("TRY_CANCEL_NULL_TASK", "&c%player% has no active Slayer task!"),
          Map.entry("TASK_CANCELLED", "&aSlayer task cancelled!"),
          Map.entry("SHOP_COST", "&7Cost: &5%points% Slayer Points"),
          Map.entry("SLAYER_POINTS", "&7Your Slayer Points: &5%points%"),
          Map.entry("NEXT_PAGE", "&7Next Page"),
          Map.entry("PREVIOUS_PAGE", "&7Previous Page"),
          Map.entry(
              "TRANSACTION_COMPLETE",
              "&6&lTRANSACTION COMPLETE! &7You have spent &5%points% &7Slayer Points."),
          Map.entry("SHOP_GUI_TITLE", "&7Slayer Master | Shop"),
          Map.entry("TOO_EXPENSIVE", "&cYou cannot afford this."),
          Map.entry("CLICK_TO_PURCHASE", "&7Click to purchase."),
          Map.entry("SLAYER_TASK", "&c&lSLAYER TASK &7Slay &f%kills% &7%entity%"),
          Map.entry("SHOP_USAGE", "&c/slayerbuy <item>"),
          Map.entry("INVALID_SHOP_ITEM", "&cThat item isn't in the shop!"),
          Map.entry("SHOP_OUT_OF_STOCK", "&cYou can't buy more of this item!"),
          Map.entry("REWARD_CLAIMED", "&6&lREWARDS CLAIMED! &7You have collected your reward."),
          Map.entry("TASK_INCOMPLETE", "&cRewards cannot be claimed for an incomplete task."),
          Map.entry("ALREADY_HAS_TASK", "&cCannot start two tasks simultaneously."),
          Map.entry("GUI_SLAYER_PROFILE_NAME", "&6Slayer Profile"),
          Map.entry(
              "GUI_PROFILE_LORE",
              "&7Tasks Completed: &2%amount%%nl%&7Slayer Points: &5%points%%nl%&7Current Task:"
                  + " &4%task%"),
          Map.entry("GUI_SHOP_NAME", "&6Slayer Shop"),
          Map.entry("GUI_SHOP_LORE", "&7Spend your hard-earned &2Slayer Points"),
          Map.entry("GUI_MONSTERS_NAME", "&cMonsters Slain"),
          Map.entry("GUI_MONSTERS_LORE", "&7How many monsters have you ended?"),
          Map.entry("GUI_CURRENT_TASK_NAME", "&eCurrent Slayer Task"),
          Map.entry(
              "GUI_CURRENT_TASK_LORE",
              "&4%task%%nl%&7%description%%nl%&7Progress: &f%kills% &8/ &f%required% &7%mob%"
                  + " &7slain"),
          Map.entry("GUI_CANCEL_TASK_NAME", "&4Cancel Task"),
          Map.entry("GUI_CANCEL_TASK_LORE", "&cClick to cancel your task"),
          Map.entry("GUI_RECEIVE_TASK_NAME", "&eReceive Task"),
          Map.entry("GUI_RECEIVE_TASK_LORE", "&7Click to receive a &4Slayer Task"),
          Map.entry("GUI_TITLE", "Slayer Master"),
          Map.entry("MONSTER_GUI_MONSTER_NAME", "&f%mob%"),
          Map.entry("MONSTER_GUI_MONSTER_LORE", "&7Number Defeated: &c%kills%"),
          Map.entry("MONSTERS_GUI_PREV_PAGE_NAME", "&7Previous Page"),
          Map.entry("MONSTERS_GUI_NEXT_PAGE_NAME", "&7Next Page"),
          Map.entry("MONSTERS_GUI_BACK_NAME", "&7Back"),
          Map.entry("MONSTERS_GUI_BACK_LORE", "&7Go back to the &4Slayer Master"),
          Map.entry("MONSTER_GUI_TITLE", "Slayer Master"),
          Map.entry("REWARD_GUI_REWARD_NAME", "&aCollect Reward"),
          Map.entry(
              "REWARD_GUI_REWARD_LORE",
              "&7You have completed your task.%nl%%nl%&7Click to collect your"
                  + " rewards:%nl%&5%points% slayer points"),
          Map.entry("REWARD_GUI_TITLE", "Slayer Master"),
          Map.entry("ACTION_BAR", "&cSlayer Progress: &4%kills% &8/ &4%required%"),
          Map.entry("SLAYER_COMPLETE", "&6&lSLAYER COMPLETE! &7Please collect your rewards."),
          Map.entry("REWARD_GUI_BACK_NAME", "&7Back"),
          Map.entry("REWARD_GUI_BACK_LORE", "&7Go back to the &4Slayer Master"),
          Map.entry("GUI_BACK_NAME", "&7Back"),
          Map.entry("GUI_BACK_LORE", "&7Go back to the &4Slayer Master"),
          Map.entry("SHOP_GUI_BACK_NAME", "&7Back"),
          Map.entry("SHOP_GUI_BACK_LORE", "&7Go back to the &4Slayer Master"));

  private Map<String, String> defaults;

  private File langFile;
  private FileConfiguration langConfig;

  public Language() {

    reloadConfig();
  }

  public void reloadConfig() {

    defaults = new HashMap<>(MSG_DEFAULTS);

    langFile = new File(Main.inst.getDataFolder(), "lang.yml");
    Main.inst.getDataFolder().mkdirs();
    if (!langFile.exists()) {
      Main.inst.saveResource("lang.yml", false);
    }

    langConfig = YamlConfiguration.loadConfiguration(langFile);

    defaults.keySet().forEach(this::get);
  }

  private String get(final String key) {

    String message = langConfig.getString(key);
    if (message == null) {
      message = defaults.getOrDefault(key, "");
      langConfig.set(key, message);
      try {
        langConfig.save(langFile);
      } catch (final IOException e) {
        e.printStackTrace();
      }
    }
    return message;
  }

  private static final Map<String, String> LEGACY_PATHS =
      Map.ofEntries(
          Map.entry("coop-complete", "COOPERATIVE_ASSIGNMENTS.COMPLETE"),
          Map.entry("coop-unavailable", "COOPERATIVE_ASSIGNMENTS.UNAVAILABLE"),
          Map.entry("coop-no-party", "COOPERATIVE_ASSIGNMENTS.NO_PARTY"),
          Map.entry("coop-none", "COOPERATIVE_ASSIGNMENTS.NONE"),
          Map.entry("coop-status", "COOPERATIVE_ASSIGNMENTS.STATUS"),
          Map.entry("coop-leader", "COOPERATIVE_ASSIGNMENTS.LEADER"),
          Map.entry("coop-started", "COOPERATIVE_ASSIGNMENTS.STARTED"),
          Map.entry("coop-closed", "COOPERATIVE_ASSIGNMENTS.CLOSED"),
          Map.entry("coop-usage", "COOPERATIVE_ASSIGNMENTS.USAGE"),
          Map.entry("coop-failed", "COOPERATIVE_ASSIGNMENTS.FAILED"),
          Map.entry("encounter-block-unknown", "ENCOUNTER_REQUIREMENTS.UNKNOWN"),
          Map.entry("encounter-block-level", "ENCOUNTER_REQUIREMENTS.LEVEL"),
          Map.entry("encounter-block-tasks", "ENCOUNTER_REQUIREMENTS.TASKS"),
          Map.entry("encounter-block-requirements", "ENCOUNTER_REQUIREMENTS.REQUIREMENTS"),
          Map.entry("encounter-block-reward", "ENCOUNTER_REQUIREMENTS.REWARD"),
          Map.entry("encounter-block-return", "ENCOUNTER_REQUIREMENTS.RETURN"),
          Map.entry("encounter-block-active", "ENCOUNTER_REQUIREMENTS.ACTIVE"),
          Map.entry("encounter-block-capacity", "ENCOUNTER_REQUIREMENTS.CAPACITY"),
          Map.entry("encounter-block-cooldown", "ENCOUNTER_REQUIREMENTS.COOLDOWN"),
          Map.entry("encounter-block-difficulty", "ENCOUNTER_REQUIREMENTS.DIFFICULTY"),
          Map.entry("encounter-block-points", "ENCOUNTER_REQUIREMENTS.POINTS"),
          Map.entry("encounter-block-arena", "ENCOUNTER_REQUIREMENTS.ARENA"),
          Map.entry("encounter-block-provider", "ENCOUNTER_REQUIREMENTS.PROVIDER"),
          Map.entry("encounter-block-spawn", "ENCOUNTER_REQUIREMENTS.SPAWN"),
          Map.entry("encounter-block-ready", "ENCOUNTER_REQUIREMENTS.READY"),
          Map.entry("encounter-block-reset", "ENCOUNTER_REQUIREMENTS.RESET"),
          Map.entry("encounter-block-unknown-player", "ENCOUNTER_REQUIREMENTS.UNKNOWN_PLAYER"),
          Map.entry("arsenal-ui-parent-link", "ARSENAL_GUI.PARENT_LINK_NAME"),
          Map.entry("arsenal-ui-children", "ARSENAL_GUI.CHILDREN_NAME"),
          Map.entry("arsenal-ui-title", "ARSENAL_GUI.TITLE"),
          Map.entry("arsenal-ui-all", "ARSENAL_GUI.ALL_NAME"),
          Map.entry("arsenal-ui-weapons", "ARSENAL_GUI.WEAPONS_NAME"),
          Map.entry("arsenal-ui-armor", "ARSENAL_GUI.ARMOR_NAME"),
          Map.entry("arsenal-ui-components", "ARSENAL_GUI.COMPONENTS_NAME"),
          Map.entry("arsenal-ui-upgrades", "ARSENAL_GUI.UPGRADES_NAME"),
          Map.entry("arsenal-ui-sets", "ARSENAL_GUI.SETS_NAME"),
          Map.entry("arsenal-ui-collection", "ARSENAL_GUI.COLLECTION_NAME"),
          Map.entry("arsenal-ui-bonuses", "ARSENAL_GUI.BONUSES_NAME"),
          Map.entry("arsenal-ui-unlocked", "ARSENAL_GUI.UNLOCKED"),
          Map.entry("arsenal-ui-locked", "ARSENAL_GUI.LOCKED"),
          Map.entry("arsenal-ui-active", "ARSENAL_GUI.ACTIVE"),
          Map.entry("arsenal-ui-inactive", "ARSENAL_GUI.INACTIVE"),
          Map.entry("arsenal-ui-effect", "ARSENAL_GUI.EFFECT"),
          Map.entry("arsenal-ui-parent", "ARSENAL_GUI.PARENT"),
          Map.entry("arsenal-ui-provider", "ARSENAL_GUI.PROVIDER"),
          Map.entry("arsenal-ui-acquired", "ARSENAL_GUI.ACQUIRED"),
          Map.entry("arsenal-ui-upgraded", "ARSENAL_GUI.UPGRADED"),
          Map.entry("arsenal-ui-previous", "ARSENAL_GUI.PREVIOUS_NAME"),
          Map.entry("arsenal-ui-next", "ARSENAL_GUI.NEXT_NAME"),
          Map.entry("arsenal-ui-page", "ARSENAL_GUI.PAGE"),
          Map.entry("arsenal-ui-discovered", "ARSENAL_GUI.DISCOVERED"),
          Map.entry("arsenal-ui-back", "ARSENAL_GUI.BACK_NAME"),
          Map.entry("arsenal-ui-confirm-title", "ARSENAL_GUI.CONFIRM_TITLE"),
          Map.entry("arsenal-ui-preview-title", "ARSENAL_GUI.PREVIEW_TITLE"),
          Map.entry("arsenal-ui-more", "ARSENAL_GUI.MORE"),
          Map.entry("arsenal-ui-confirm", "ARSENAL_GUI.CONFIRM_NAME"),
          Map.entry("arsenal-ui-craft", "ARSENAL_GUI.CRAFT_NAME"),
          Map.entry("arsenal-ui-upgrade", "ARSENAL_GUI.UPGRADE_NAME"),
          Map.entry("arsenal-parent", "ARSENAL.PARENT"),
          Map.entry("arsenal-missing-parent", "ARSENAL.MISSING_PARENT"),
          Map.entry("arsenal-missing-component", "ARSENAL.MISSING_COMPONENT"),
          Map.entry("arsenal-diagnostic-config", "ARSENAL_DIAGNOSTICS.CONFIG"),
          Map.entry("arsenal-diagnostic-migration", "ARSENAL_DIAGNOSTICS.MIGRATION"),
          Map.entry("arsenal-diagnostic-component", "ARSENAL_DIAGNOSTICS.COMPONENT"),
          Map.entry("arsenal-diagnostic-equipment", "ARSENAL_DIAGNOSTICS.EQUIPMENT"),
          Map.entry("arsenal-diagnostic-set", "ARSENAL_DIAGNOSTICS.SET"),
          Map.entry("arsenal-diagnostic-modifier", "ARSENAL_DIAGNOSTICS.MODIFIER"),
          Map.entry("arsenal-diagnostic-callback", "ARSENAL_DIAGNOSTICS.CALLBACK"),
          Map.entry("arsenal-diagnostic-craft", "ARSENAL_DIAGNOSTICS.CRAFT"),
          Map.entry("arsenal-diagnostic-recovery", "ARSENAL_DIAGNOSTICS.RECOVERY"),
          Map.entry("arsenal-diagnostic-background", "ARSENAL_DIAGNOSTICS.BACKGROUND"),
          Map.entry("arsenal-diagnostic-prune", "ARSENAL_DIAGNOSTICS.PRUNE"),
          Map.entry("arsenal-diagnostic-save", "ARSENAL_DIAGNOSTICS.SAVE"),
          Map.entry("arsenal-ui-recovery-state", "ARSENAL_GUI.RECOVERY_STATE"),
          Map.entry("arsenal-player", "ARSENAL.PLAYER"),
          Map.entry("arsenal-unlocked", "ARSENAL.UNLOCKED"),
          Map.entry("arsenal-locked", "ARSENAL.LOCKED"),
          Map.entry("arsenal-usage", "ARSENAL.USAGE"),
          Map.entry("arsenal-unknown", "ARSENAL.UNKNOWN"),
          Map.entry("arsenal-bonuses", "ARSENAL.BONUSES"),
          Map.entry("arsenal-ingredients", "ARSENAL.INGREDIENTS"),
          Map.entry("arsenal-crafted", "ARSENAL.CRAFTED"),
          Map.entry("arsenal-busy", "ARSENAL.BUSY"),
          Map.entry("arsenal-cancelled", "ARSENAL.CANCELLED"),
          Map.entry("arsenal-changed", "ARSENAL.CHANGED"),
          Map.entry("arsenal-failed", "ARSENAL.FAILED"),
          Map.entry("arsenal-pending", "ARSENAL.PENDING"),
          Map.entry("arsenal-denied", "ARSENAL.DENIED"),
          Map.entry("arsenal-recovery-usage", "ARSENAL.RECOVERY_USAGE"),
          Map.entry("arsenal-no-pending", "ARSENAL.NO_PENDING"),
          Map.entry("arsenal-ui-recovery-record", "ARSENAL_GUI.RECOVERY_RECORD"),
          Map.entry("arsenal-already-recorded", "ARSENAL.ALREADY_RECORDED"),
          Map.entry("arsenal-resolved", "ARSENAL.RESOLVED"),
          Map.entry("arsenal-space", "ARSENAL.SPACE"),
          Map.entry(
              "encounter-diagnostic-arena-cleanup-failed",
              "ENCOUNTER_DIAGNOSTICS.ARENA_CLEANUP_FAILED"),
          Map.entry(
              "encounter-diagnostic-invalid-encounter", "ENCOUNTER_DIAGNOSTICS.INVALID_ENCOUNTER"),
          Map.entry(
              "encounter-diagnostic-provider-failed", "ENCOUNTER_DIAGNOSTICS.PROVIDER_FAILED"),
          Map.entry(
              "encounter-diagnostic-encounter-spawn-failed",
              "ENCOUNTER_DIAGNOSTICS.ENCOUNTER_SPAWN_FAILED"),
          Map.entry(
              "encounter-diagnostic-invalid-encounter-milestone",
              "ENCOUNTER_DIAGNOSTICS.INVALID_ENCOUNTER_MILESTONE"),
          Map.entry(
              "encounter-diagnostic-invalid-encounter-drop",
              "ENCOUNTER_DIAGNOSTICS.INVALID_ENCOUNTER_DROP"),
          Map.entry(
              "encounter-diagnostic-encounter-reward-requires-recovery",
              "ENCOUNTER_DIAGNOSTICS.ENCOUNTER_REWARD_REQUIRES_RECOVERY"),
          Map.entry(
              "encounter-diagnostic-cannot-inspect-reward-journal",
              "ENCOUNTER_DIAGNOSTICS.CANNOT_INSPECT_REWARD_JOURNAL"),
          Map.entry(
              "encounter-diagnostic-arena-respawn-recovery",
              "ENCOUNTER_DIAGNOSTICS.ARENA_RESPAWN_RECOVERY"),
          Map.entry(
              "encounter-diagnostic-reward-recovery", "ENCOUNTER_DIAGNOSTICS.REWARD_RECOVERY"),
          Map.entry("encounter-diagnostic-ability-failed", "ENCOUNTER_DIAGNOSTICS.ABILITY_FAILED"),
          Map.entry(
              "encounter-diagnostic-slayer-arena-return-pending",
              "ENCOUNTER_DIAGNOSTICS.SLAYER_ARENA_RETURN_PENDING"),
          Map.entry(
              "encounter-diagnostic-slayer-private-arena-cleanup-deferred",
              "ENCOUNTER_DIAGNOSTICS.SLAYER_PRIVATE_ARENA_CLEANUP_DEFERRED"),
          Map.entry("encounter-arena-private", "ENCOUNTERS.ARENA_PRIVATE"),
          Map.entry("encounter-assignment-line", "ENCOUNTERS.ASSIGNMENT_LINE"),
          Map.entry("encounter-spawn", "ENCOUNTERS.SPAWN"),
          Map.entry("encounter-inventory-full", "ENCOUNTERS.INVENTORY_FULL"),
          Map.entry("encounter-victory", "ENCOUNTERS.VICTORY"),
          Map.entry("encounter-unavailable", "ENCOUNTERS.UNAVAILABLE"),
          Map.entry("boss-assignment-start", "ENCOUNTERS.BOSS_ASSIGNMENT_START"),
          Map.entry("encounter-recovery-entry", "ENCOUNTER_RECOVERY.ENTRY"),
          Map.entry("encounter-recovery-resolved", "ENCOUNTER_RECOVERY.RESOLVED"),
          Map.entry("encounter-recovery-failed", "ENCOUNTER_RECOVERY.FAILED"),
          Map.entry("encounter-reward-pending", "ENCOUNTERS.REWARD_PENDING"),
          Map.entry("encounter-none", "ENCOUNTERS.NONE"),
          Map.entry("encounter-phase-default", "ENCOUNTERS.PHASE_DEFAULT"),
          Map.entry("encounter-stat-line", "ENCOUNTERS.STAT_LINE"),
          Map.entry("encounter-menu-browse", "ENCOUNTER_GUI.BROWSE_TITLE"),
          Map.entry("encounter-menu-collection", "ENCOUNTER_GUI.COLLECTION_TITLE"),
          Map.entry("encounter-menu-kills", "ENCOUNTER_GUI.KILLS"),
          Map.entry("encounter-menu-unlocked", "ENCOUNTER_GUI.UNLOCKED"),
          Map.entry("encounter-menu-locked", "ENCOUNTER_GUI.LOCKED"),
          Map.entry("encounter-menu-required-kills", "ENCOUNTER_GUI.REQUIRED_KILLS"),
          Map.entry("encounter-menu-cost", "ENCOUNTER_GUI.COST"),
          Map.entry("encounter-menu-reward", "ENCOUNTER_GUI.REWARD"),
          Map.entry("encounter-menu-cooldown", "ENCOUNTER_GUI.COOLDOWN"),
          Map.entry("encounter-menu-previous", "ENCOUNTER_GUI.PREVIOUS_NAME"),
          Map.entry("encounter-menu-next", "ENCOUNTER_GUI.NEXT_NAME"),
          Map.entry("encounter-menu-assignment", "ENCOUNTER_GUI.ASSIGNMENT_NAME"),
          Map.entry("encounter-menu-summon", "ENCOUNTER_GUI.SUMMON_NAME"),
          Map.entry("encounter-menu-accept", "ENCOUNTER_GUI.ACCEPT_NAME"),
          Map.entry("encounter-menu-bonus", "ENCOUNTER_GUI.BONUS"),
          Map.entry("encounter-menu-back", "ENCOUNTER_GUI.BACK_NAME"),
          Map.entry("encounter-menu-abandon", "ENCOUNTER_GUI.ABANDON_NAME"),
          Map.entry("master-tier", "MASTERS.TIER"),
          Map.entry("master-shop-hint", "MASTERS.SHOP_HINT"),
          Map.entry("master-shop-title", "MASTERS.SHOP_TITLE"),
          Map.entry("masters-title", "MASTERS.TITLE"),
          Map.entry("master-locked", "MASTERS.LOCKED"),
          Map.entry("master-player-only", "MASTERS.PLAYER_ONLY"),
          Map.entry("master-completed", "MASTERS.COMPLETED"),
          Map.entry("master-xp", "MASTERS.XP"),
          Map.entry("master-points", "MASTERS.POINTS"),
          Map.entry("unlock-locked", "UNLOCKS.LOCKED"),
          Map.entry("unlock-available", "UNLOCKS.AVAILABLE"),
          Map.entry("unlock-category-task", "UNLOCKS.CATEGORY_TASK"),
          Map.entry("unlock-category-master", "UNLOCKS.CATEGORY_MASTER"),
          Map.entry("unlock-category-shop_item", "UNLOCKS.CATEGORY_SHOP_ITEM"),
          Map.entry("admin-info", "PROGRESSION.ADMIN_INFO"),
          Map.entry("admin-no-change", "PROGRESSION.ADMIN_NO_CHANGE"),
          Map.entry("admin-updated", "PROGRESSION.ADMIN_UPDATED"),
          Map.entry("boost-set", "PROGRESSION.BOOST_SET"),
          Map.entry("cancel-disabled", "COMMANDS.CANCEL_DISABLED"),
          Map.entry("command-denied", "COMMANDS.COMMAND_DENIED"),
          Map.entry("delivery-not-resolved", "PROGRESSION.DELIVERY_NOT_RESOLVED"),
          Map.entry("delivery-resolved", "PROGRESSION.DELIVERY_RESOLVED"),
          Map.entry("givepointscommand-1", "COMMANDS.GIVEPOINTSCOMMAND_1"),
          Map.entry("givepointscommand-2", "COMMANDS.GIVEPOINTSCOMMAND_2"),
          Map.entry("givepointscommand-3", "COMMANDS.GIVEPOINTSCOMMAND_3"),
          Map.entry("gui-back", "PROGRESSION_GUI.BACK_NAME"),
          Map.entry("gui-boost", "PROGRESSION_GUI.BOOST_NAME"),
          Map.entry("gui-history", "PROGRESSION_GUI.HISTORY_NAME"),
          Map.entry("gui-level", "PROGRESSION_GUI.LEVEL"),
          Map.entry("gui-multiplier-value", "PROGRESSION_GUI.MULTIPLIER_VALUE"),
          Map.entry("gui-profile", "PROGRESSION_GUI.PROFILE_NAME"),
          Map.entry("gui-remaining", "PROGRESSION_GUI.REMAINING"),
          Map.entry("gui-rewards", "PROGRESSION_GUI.REWARDS_NAME"),
          Map.entry("gui-title", "PROGRESSION_GUI.TITLE"),
          Map.entry("gui-virtual", "PROGRESSION_GUI.VIRTUAL"),
          Map.entry("gui-xp", "PROGRESSION_GUI.XP"),
          Map.entry("history-date-pattern", "XP_HISTORY.DATE_PATTERN"),
          Map.entry("history-delta", "XP_HISTORY.DELTA"),
          Map.entry("history-empty", "XP_HISTORY.EMPTY"),
          Map.entry("history-separator", "XP_HISTORY.SEPARATOR"),
          Map.entry("history-total", "XP_HISTORY.TOTAL"),
          Map.entry("level-up", "PROGRESSION.LEVEL_UP"),
          Map.entry("milestone", "PROGRESSION.MILESTONE"),
          Map.entry("monster-xp", "PROGRESSION.MONSTER_XP"),
          Map.entry("next", "GENERAL.NEXT"),
          Map.entry("no-eligible-tasks", "ASSIGNMENTS.NO_ELIGIBLE_TASKS"),
          Map.entry("no-task", "GENERAL.NO_TASK"),
          Map.entry("opened-menu", "COMMANDS.OPENED_MENU"),
          Map.entry("placeholder-unavailable", "GENERAL.PLACEHOLDER_UNAVAILABLE"),
          Map.entry("player-offline", "COMMANDS.PLAYER_OFFLINE"),
          Map.entry("points-updated", "COMMANDS.POINTS_UPDATED"),
          Map.entry("previous", "GENERAL.PREVIOUS"),
          Map.entry("profile-level", "PROGRESSION_PROFILE.LEVEL"),
          Map.entry("profile-max", "PROGRESSION_PROFILE.MAX"),
          Map.entry("profile-next", "PROGRESSION_PROFILE.NEXT"),
          Map.entry("profile-xp", "PROGRESSION_PROFILE.XP"),
          Map.entry("progressioncommand-1", "PROGRESSION.PROGRESSIONCOMMAND_1"),
          Map.entry("progressioncommand-2", "PROGRESSION.PROGRESSIONCOMMAND_2"),
          Map.entry("progressioncommand-3", "PROGRESSION.PROGRESSIONCOMMAND_3"),
          Map.entry("reloaded", "COMMANDS.RELOADED"),
          Map.entry("slayercommand-1", "COMMANDS.SLAYERCOMMAND_1"),
          Map.entry("slayercommand-2", "COMMANDS.SLAYERCOMMAND_2"),
          Map.entry("source-admin", "XP_HISTORY.SOURCE_ADMIN"),
          Map.entry("source-api", "XP_HISTORY.SOURCE_API"),
          Map.entry("source-gameplay", "XP_HISTORY.SOURCE_GAMEPLAY"),
          Map.entry("source-monster", "XP_HISTORY.SOURCE_MONSTER"),
          Map.entry("source-task_completion", "XP_HISTORY.SOURCE_TASK_COMPLETION"),
          Map.entry("source-unknown", "XP_HISTORY.SOURCE_UNKNOWN"),
          Map.entry("threshold-row", "PROGRESSION.THRESHOLD_ROW"),
          Map.entry("unlocks-title", "UNLOCKS.UNLOCKS_TITLE"),
          Map.entry("usage-slayerlevel", "COMMANDS.USAGE_SLAYERLEVEL"),
          Map.entry("usage-slayerprogress", "COMMANDS.USAGE_SLAYERPROGRESS"),
          Map.entry("usage-slayerxp", "COMMANDS.USAGE_SLAYERXP"),
          Map.entry("xp-gain", "PROGRESSION.XP_GAIN"),
          Map.entry("assignment-info", "ASSIGNMENTS.INFO"),
          Map.entry("assignment-usage", "ASSIGNMENTS.USAGE"),
          Map.entry("assignment-success", "ASSIGNMENTS.SUCCESS"),
          Map.entry("assignment-failed", "ASSIGNMENTS.FAILED"),
          Map.entry("assignment-title", "ASSIGNMENTS.TITLE"),
          Map.entry("assignment-block-click", "ASSIGNMENTS.BLOCK_CLICK"),
          Map.entry("assignment-prefer-click", "ASSIGNMENTS.PREFER_CLICK"),
          Map.entry("assignment-skip", "ASSIGNMENTS.SKIP"),
          Map.entry("assignment-extend", "ASSIGNMENTS.EXTEND"),
          Map.entry("assignment-reputation", "ASSIGNMENTS.REPUTATION"),
          Map.entry("assignment-confirm", "ASSIGNMENTS.CONFIRM"),
          Map.entry("requirement-permission", "UNLOCKS.REQUIREMENT_PERMISSION"),
          Map.entry("requirement-reputation", "UNLOCKS.REQUIREMENT_REPUTATION"),
          Map.entry("npc-usage", "NPCS.USAGE"),
          Map.entry("npc-player-only", "NPCS.PLAYER_ONLY"),
          Map.entry("npc-no-target", "NPCS.NO_TARGET"),
          Map.entry("party-busy", "PARTIES.BUSY"),
          Map.entry("party-cancelled", "PARTIES.CANCELLED"),
          Map.entry("npc-success", "NPCS.SUCCESS"),
          Map.entry("npc-failed", "NPCS.FAILED"),
          Map.entry("party-ui-ready", "PARTY_GUI.READY"),
          Map.entry("party-ui-not-ready", "PARTY_GUI.NOT_READY"),
          Map.entry("party-ui-leader", "PARTY_GUI.LEADER"),
          Map.entry("party-ui-member", "PARTY_GUI.MEMBER"),
          Map.entry("party-ui-create", "PARTY_GUI.CREATE_NAME"),
          Map.entry("party-ui-browse", "PARTY_GUI.BROWSE_NAME"),
          Map.entry("party-ui-inbox", "PARTY_GUI.INBOX_NAME"),
          Map.entry("party-ui-members", "PARTY_GUI.MEMBERS_NAME"),
          Map.entry("party-ui-leave", "PARTY_GUI.LEAVE_NAME"),
          Map.entry("party-ui-invite", "PARTY_GUI.INVITE_NAME"),
          Map.entry("party-ui-public", "PARTY_GUI.PUBLIC"),
          Map.entry("party-ui-private", "PARTY_GUI.PRIVATE"),
          Map.entry("party-ui-disband", "PARTY_GUI.DISBAND_NAME"),
          Map.entry("party-ui-previous", "PARTY_GUI.PREVIOUS_NAME"),
          Map.entry("party-ui-next", "PARTY_GUI.NEXT_NAME"),
          Map.entry("party-ui-back", "PARTY_GUI.BACK_NAME"),
          Map.entry("party-ui-accept", "PARTY_GUI.ACCEPT_NAME"),
          Map.entry("party-ui-decline", "PARTY_GUI.DECLINE_NAME"),
          Map.entry("party-ui-promote", "PARTY_GUI.PROMOTE_NAME"),
          Map.entry("party-ui-kick", "PARTY_GUI.KICK_NAME"),
          Map.entry("party-ui-confirm", "PARTY_GUI.CONFIRM_NAME"),
          Map.entry("party-ui-cancel", "PARTY_GUI.CANCEL_NAME"),
          Map.entry("party-denied", "PARTIES.DENIED"),
          Map.entry("party-disabled", "PARTIES.DISABLED"),
          Map.entry("party-help", "PARTIES.HELP"),
          Map.entry("party-failed", "PARTIES.FAILED"),
          Map.entry("party-success", "PARTIES.SUCCESS"),
          Map.entry("party-leader", "PARTIES.LEADER"),
          Map.entry("party-ready-suffix", "PARTIES.READY_SUFFIX"),
          Map.entry("party-invited", "PARTIES.INVITED"),
          Map.entry("party-ui-home", "PARTY_GUI.HOME"));

  /** Resolves a feature-specific message, retaining support for old language files. */
  public static String message(final String key, final String fallback) {
    return Main.inst.getLanguage().resolveMessage(key, fallback);
  }

  private String resolveMessage(final String key, final String fallback) {
    final String path = LEGACY_PATHS.getOrDefault(key, key);
    final String oldKey =
        LEGACY_PATHS.containsKey(key)
            ? key
            : LEGACY_PATHS.entrySet().stream()
                .filter(entry -> entry.getValue().equals(path))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(key);
    final String legacy =
        Main.inst
            .getConfig()
            .getString(
                "progression.messages." + oldKey,
                oldKey.equals("level-up")
                    ? Main.inst.getConfig().getString("progression.level-up-message", fallback)
                    : fallback);
    return Chat.format(
        langConfig.getString(path, langConfig.getString("PROGRESSION." + oldKey, legacy)));
  }

  /** Retained for compatibility with callers using the original progression message API. */
  public String progression(final String key, final String fallback) {
    return resolveMessage(key, fallback);
  }

  public String slayerComplete() {

    return Chat.format(get("SLAYER_COMPLETE"));
  }

  public String playerOffline(final String player) {

    return Chat.format(get("PLAYER_OFFLINE").replace("%player%", player));
  }

  public String tryCancelCompletedTask(final String player) {

    return Chat.format(get("TRY_CANCEL_COMPLETED_TASK").replace("%player%", player));
  }

  public String tryCancelNullTask(final String player) {

    return Chat.format(get("TRY_CANCEL_NULL_TASK").replace("%player%", player));
  }

  public String taskCancelled() {

    return Chat.format(get("TASK_CANCELLED"));
  }

  public String shopCost(final int points) {

    return Chat.format(get("SHOP_COST").replace("%points%", String.valueOf(points)));
  }

  public String slayerPoints(final int points) {

    return Chat.format(get("SLAYER_POINTS").replace("%points%", String.valueOf(points)));
  }

  public String nextPage() {

    return Chat.format(get("NEXT_PAGE"));
  }

  public String previousPage() {

    return Chat.format(get("PREVIOUS_PAGE"));
  }

  public String transactionComplete(final int points) {

    return Chat.format(get("TRANSACTION_COMPLETE").replace("%points%", String.valueOf(points)));
  }

  public String shopGuiTitle() {

    return Chat.format(get("SHOP_GUI_TITLE"));
  }

  public String tooExpensive() {

    return Chat.format(get("TOO_EXPENSIVE"));
  }

  public String clickToPurchase() {

    return Chat.format(get("CLICK_TO_PURCHASE"));
  }

  public String slayerTask(final int kills, final String entity) {

    return Chat.format(
        get("SLAYER_TASK").replace("%kills%", String.valueOf(kills)).replace("%entity%", entity));
  }

  public String shopUsage() {

    return Chat.format(get("SHOP_USAGE"));
  }

  public String invalidShopItem() {

    return Chat.format(get("INVALID_SHOP_ITEM"));
  }

  public String shopOutOfStock() {

    return Chat.format(get("SHOP_OUT_OF_STOCK"));
  }

  public String rewardClaimed() {

    return Chat.format(get("REWARD_CLAIMED"));
  }

  public String taskNotComplete() {

    return Chat.format(get("TASK_INCOMPLETE"));
  }

  public String alreadyHasTask() {

    return Chat.format(get("ALREADY_HAS_TASK"));
  }

  public String slayerProfileName() {

    return Chat.format(get("GUI_SLAYER_PROFILE_NAME"));
  }

  public List<String> profileLore(final int amount, final int points, final String task) {

    return Arrays.asList(
        Chat.format(
                get("GUI_PROFILE_LORE")
                    .replace("%amount%", String.valueOf(amount))
                    .replace("%points%", String.valueOf(points))
                    .replace("%task%", task))
            .split("%nl%"));
  }

  public String shopName() {

    return Chat.format(get("GUI_SHOP_NAME"));
  }

  public List<String> shopLore() {

    return Arrays.asList(Chat.format(get("GUI_SHOP_LORE")).split("%nl%"));
  }

  public String monstersName() {

    return Chat.format(get("GUI_MONSTERS_NAME"));
  }

  public List<String> monstersLore() {

    return Arrays.asList(Chat.format(get("GUI_MONSTERS_LORE")).split("%nl%"));
  }

  public String currentTaskName() {

    return Chat.format(get("GUI_CURRENT_TASK_NAME"));
  }

  public List<String> currentTaskProgress(
      final String task,
      final List<String> description,
      final int kills,
      final int required,
      final String mob) {

    return Arrays.asList(
        Chat.format(
                get("GUI_CURRENT_TASK_LORE")
                    .replace("%task%", task)
                    .replace("%description%", String.join("%nl%", description))
                    .replace("%kills%", String.valueOf(kills))
                    .replace("%required%", String.valueOf(required))
                    .replace("%mob%", mob))
            .split("%nl%"));
  }

  public String cancelTaskName() {

    return Chat.format(get("GUI_CANCEL_TASK_NAME"));
  }

  public List<String> cancelTaskLore() {

    return Arrays.asList(Chat.format(get("GUI_CANCEL_TASK_LORE")).split("%nl%"));
  }

  public String receiveTaskName() {

    return Chat.format(get("GUI_RECEIVE_TASK_NAME"));
  }

  public List<String> receiveTaskLore() {

    return Arrays.asList(Chat.format(get("GUI_RECEIVE_TASK_LORE")).split("%nl%"));
  }

  public String guiTitle() {

    return Chat.format(get("GUI_TITLE"));
  }

  public String monsterGuiMonsterName(final String mob) {

    return Chat.format(get("MONSTER_GUI_MONSTER_NAME").replace("%mob%", mob));
  }

  public String monsterGuiMonsterLore(final int kills) {

    return Chat.format(get("MONSTER_GUI_MONSTER_LORE").replace("%kills%", String.valueOf(kills)));
  }

  public String monstersGuiPrevPageName() {

    return Chat.format(get("MONSTERS_GUI_PREV_PAGE_NAME"));
  }

  public String monstersGuiNextPageName() {

    return Chat.format(get("MONSTERS_GUI_NEXT_PAGE_NAME"));
  }

  public String monstersGuiBackName() {

    return Chat.format(get("MONSTERS_GUI_BACK_NAME"));
  }

  public List<String> monstersGuiBackLore() {

    return Arrays.asList(Chat.format(get("MONSTERS_GUI_BACK_LORE")).split("%nl%"));
  }

  public String monsterGuiTitle() {

    return Chat.format(get("MONSTER_GUI_TITLE"));
  }

  public String rewardGuiRewardName() {

    return Chat.format(get("REWARD_GUI_REWARD_NAME"));
  }

  public List<String> rewardGuiRewardLore(final int points) {

    return Arrays.asList(
        Chat.format(get("REWARD_GUI_REWARD_LORE").replace("%points%", String.valueOf(points)))
            .split("%nl%"));
  }

  public String rewardGuiTitle() {

    return Chat.format(get("REWARD_GUI_TITLE"));
  }

  public String actionBar(final int kills, final int required) {

    return Chat.format(
        get("ACTION_BAR")
            .replace("%kills%", String.valueOf(kills))
            .replace("%required%", String.valueOf(required)));
  }

  public String rewardGuiBackName() {

    return Chat.format(get("REWARD_GUI_BACK_NAME"));
  }

  public List<String> rewardGuiBackLore() {

    return Arrays.asList(Chat.format(get("REWARD_GUI_BACK_LORE")).split("%nl%"));
  }

  public String guiBackName() {

    return Chat.format(get("GUI_BACK_NAME"));
  }

  public List<String> guiBackLore() {

    return Arrays.asList(Chat.format(get("GUI_BACK_LORE")).split("%nl%"));
  }

  public String shopGuiBackName() {

    return Chat.format(get("SHOP_GUI_BACK_NAME"));
  }

  public List<String> shopGuiBackLore() {

    return Arrays.asList(Chat.format(get("SHOP_GUI_BACK_LORE")).split("%nl%"));
  }
}
