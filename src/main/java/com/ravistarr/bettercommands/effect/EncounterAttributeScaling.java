package com.ravistarr.bettercommands.effect;

import com.ravistarr.bettercommands.BetterCommandsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class EncounterAttributeScaling {
    public static final Identifier RAID_HEALTH_MODIFIER_ID = id("raid_health");
    public static final Identifier RAID_DAMAGE_MODIFIER_ID = id("raid_damage");
    public static final Identifier TRIAL_HEALTH_MODIFIER_ID = id("trial_health");
    public static final Identifier TRIAL_DAMAGE_MODIFIER_ID = id("trial_damage");

    private EncounterAttributeScaling() {
    }

    public static void applyRaid(
        LivingEntity entity,
        long omenLevel,
        double maximumHealthMultiplier,
        double maximumDamageMultiplier
    ) {
        apply(
            entity,
            EffectScaling.raidHealthMultiplier(omenLevel, maximumHealthMultiplier),
            EffectScaling.raidDamageMultiplier(omenLevel, maximumDamageMultiplier),
            RAID_HEALTH_MODIFIER_ID,
            RAID_DAMAGE_MODIFIER_ID
        );
    }

    public static void applyTrial(
        LivingEntity entity,
        long omenLevel,
        double maximumHealthMultiplier,
        double maximumDamageMultiplier
    ) {
        apply(
            entity,
            EffectScaling.raidHealthMultiplier(omenLevel, maximumHealthMultiplier),
            EffectScaling.raidDamageMultiplier(omenLevel, maximumDamageMultiplier),
            TRIAL_HEALTH_MODIFIER_ID,
            TRIAL_DAMAGE_MODIFIER_ID
        );
    }

    private static void apply(
        LivingEntity entity,
        double healthMultiplier,
        double damageMultiplier,
        Identifier healthModifierId,
        Identifier damageModifierId
    ) {
        AttributeInstance health = entity.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance damage = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (
            healthMultiplier <= 1.0
                && damageMultiplier <= 1.0
                && (health == null || health.getModifier(healthModifierId) == null)
                && (damage == null || damage.getModifier(damageModifierId) == null)
        ) {
            return;
        }

        if (health != null) {
            double oldMaximum = entity.getMaxHealth();
            float oldHealth = entity.getHealth();
            replaceMultiplier(health, healthModifierId, healthMultiplier);
            double newMaximum = entity.getMaxHealth();
            double healthFraction = oldMaximum > 0.0 ? oldHealth / oldMaximum : 1.0;
            entity.setHealth((float) Math.min(newMaximum, Math.max(0.0, newMaximum * healthFraction)));
        }

        if (damage != null) {
            replaceMultiplier(damage, damageModifierId, damageMultiplier);
        }
    }

    private static void replaceMultiplier(AttributeInstance attribute, Identifier id, double multiplier) {
        attribute.removeModifier(id);
        if (multiplier > 1.0) {
            attribute.addPermanentModifier(
                new AttributeModifier(id, multiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            );
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(BetterCommandsMod.LEGACY_EFFECT_NAMESPACE, path);
    }
}
