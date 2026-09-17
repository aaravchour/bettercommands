package com.ravistarr.bettereffectcommand.util;

/**
 * Fixed gameplay limits shared by logical client and server execution.
 *
 * <p>These values are deliberately not read from local configuration. Vanilla
 * predicts several movement and attribute paths on the client, so one compiled
 * set of limits prevents a dedicated server and its clients from disagreeing
 * about effective effect strength.</p>
 */
public final class GameplayLimits {
    public static final int MOVEMENT_AMPLIFIER = 64;
    public static final double INSTANT_EFFECT_AMOUNT = 1_000_000.0;
    public static final float ABSORPTION_AMOUNT = 2_048.0F;
    public static final int RAID_EXTRA_WAVES = 8;
    public static final double RAID_MOB_MULTIPLIER = 3.0;
    public static final double RAID_HEALTH_MULTIPLIER = 4.0;
    public static final double RAID_DAMAGE_MULTIPLIER = 3.0;
    public static final double TRIAL_MOB_MULTIPLIER = 3.0;
    public static final int TRIAL_SIMULTANEOUS_BONUS = 6;
    public static final int TRIAL_SPAWN_INTERVAL_TICKS = 10;
    public static final int EXTRA_REWARD_ROLLS = 3;
    public static final int HERO_OF_THE_VILLAGE_LEVEL = 10;

    private GameplayLimits() {
    }
}
