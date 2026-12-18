package com.ravistarr.bettercommands.usability;

import java.util.Map;

/**
 * Game rule names from before 26.4, mapped to today's. Taken from the game's own world upgrader
 * ({@code GameRuleRegistryFix}). Inverted rules flipped meaning when renamed: the old
 * {@code disableRaids true} is the new {@code raids false}.
 */
public final class OldGameRuleNames {
    public record Rename(String newName, boolean inverted) {
    }

    public static final Map<String, Rename> RENAMES = Map.ofEntries(
        entry("allowEnteringNetherUsingPortals", "allow_entering_nether_using_portals", false),
        entry("announceAdvancements", "show_advancement_messages", false),
        entry("blockExplosionDropDecay", "block_explosion_drop_decay", false),
        entry("commandBlockOutput", "command_block_output", false),
        entry("enableCommandBlocks", "command_blocks_work", false),
        entry("commandBlocksEnabled", "command_blocks_work", false),
        entry("commandModificationBlockLimit", "max_block_modifications", false),
        entry("disableElytraMovementCheck", "elytra_movement_check", true),
        entry("disablePlayerMovementCheck", "player_movement_check", true),
        entry("disableRaids", "raids", true),
        entry("doDaylightCycle", "advance_time", false),
        entry("doEntityDrops", "entity_drops", false),
        entry("doImmediateRespawn", "immediate_respawn", false),
        entry("doInsomnia", "spawn_phantoms", false),
        entry("doLimitedCrafting", "limited_crafting", false),
        entry("doMobLoot", "mob_drops", false),
        entry("doMobSpawning", "spawn_mobs", false),
        entry("doPatrolSpawning", "spawn_patrols", false),
        entry("doTileDrops", "block_drops", false),
        entry("doTraderSpawning", "spawn_wandering_traders", false),
        entry("doVinesSpread", "spread_vines", false),
        entry("doWardenSpawning", "spawn_wardens", false),
        entry("doWeatherCycle", "advance_weather", false),
        entry("drowningDamage", "drowning_damage", false),
        entry("enderPearlsVanishOnDeath", "ender_pearls_vanish_on_death", false),
        entry("fallDamage", "fall_damage", false),
        entry("fireDamage", "fire_damage", false),
        entry("forgiveDeadPlayers", "forgive_dead_players", false),
        entry("freezeDamage", "freeze_damage", false),
        entry("globalSoundEvents", "global_sound_events", false),
        entry("keepInventory", "keep_inventory", false),
        entry("lavaSourceConversion", "lava_source_conversion", false),
        entry("locatorBar", "locator_bar", false),
        entry("logAdminCommands", "log_admin_commands", false),
        entry("maxCommandChainLength", "max_command_sequence_length", false),
        entry("maxCommandForkCount", "max_command_forks", false),
        entry("maxEntityCramming", "max_entity_cramming", false),
        entry("minecartMaxSpeed", "max_minecart_speed", false),
        entry("mobExplosionDropDecay", "mob_explosion_drop_decay", false),
        entry("mobGriefing", "mob_griefing", false),
        entry("naturalRegeneration", "natural_health_regeneration", false),
        entry("playersNetherPortalCreativeDelay", "players_nether_portal_creative_delay", false),
        entry("playersNetherPortalDefaultDelay", "players_nether_portal_default_delay", false),
        entry("playersSleepingPercentage", "players_sleeping_percentage", false),
        entry("projectilesCanBreakBlocks", "projectiles_can_break_blocks", false),
        entry("pvp", "pvp", false),
        entry("randomTickSpeed", "random_tick_speed", false),
        entry("reducedDebugInfo", "reduced_debug_info", false),
        entry("sendCommandFeedback", "send_command_feedback", false),
        entry("showDeathMessages", "show_death_messages", false),
        entry("snowAccumulationHeight", "max_snow_accumulation_height", false),
        entry("spawnMonsters", "spawn_monsters", false),
        entry("spawnRadius", "respawn_radius", false),
        entry("spawnerBlocksEnabled", "spawner_blocks_work", false),
        entry("spectatorsGenerateChunks", "spectators_generate_chunks", false),
        entry("tntExplodes", "tnt_explodes", false),
        entry("tntExplosionDropDecay", "tnt_explosion_drop_decay", false),
        entry("universalAnger", "universal_anger", false),
        entry("waterSourceConversion", "water_source_conversion", false));

    private OldGameRuleNames() {
    }

    private static Map.Entry<String, Rename> entry(String oldName, String newName, boolean inverted) {
        return Map.entry(oldName, new Rename(newName, inverted));
    }
}
