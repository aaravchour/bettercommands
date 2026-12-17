package com.ravistarr.bettercommands.attribute;

import com.ravistarr.bettercommands.BetterCommandsMod;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.mixin.attribute.AttributeInstanceInvoker;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Replaces vanilla's per-attribute caps ({@code RangedAttribute#sanitizeValue}) with
 * configurable ranges for {@code /attribute}.
 *
 * <p>Two sets of limits exist in one JVM. The server (dedicated or integrated) uses the
 * config file. The client render thread uses whatever the server it is connected to sent,
 * so client prediction always matches the server; with no limits received, it is vanilla.
 */
public final class AttributeLimits {
    /** Attributes lifted by default, with the default range and the hard ceiling for each. */
    public static final Map<Identifier, Preset> PRESETS = presets();

    /**
     * Fractions and probabilities whose game logic breaks outside vanilla's range, so they
     * can never be overridden.
     */
    public static final Set<Identifier> LOCKED = Set.of(
        mc("knockback_resistance"), mc("explosion_knockback_resistance"), mc("gravity"),
        mc("movement_efficiency"), mc("water_movement_efficiency"), mc("sneaking_speed"),
        mc("burning_time"), mc("oxygen_bonus"), mc("spawn_reinforcements")
    );

    public record Preset(AttributeRange defaults, AttributeRange ceiling) {
    }

    private static volatile Map<Attribute, AttributeRange> serverLimits = Map.of();
    private static volatile Map<Identifier, AttributeRange> serverLimitsById = Map.of();
    private static volatile Map<Attribute, AttributeRange> clientLimits = Map.of();
    private static volatile BooleanSupplier onClientThread = () -> false;

    private AttributeLimits() {
    }

    private static Identifier mc(String path) {
        return Identifier.withDefaultNamespace(path);
    }

    private static Map<Identifier, Preset> presets() {
        Map<Identifier, Preset> map = new LinkedHashMap<>();
        map.put(mc("max_health"), preset(1, 1.0E6, 1, 1.0E9));
        map.put(mc("max_absorption"), preset(0, 1.0E6, 0, 1.0E9));
        map.put(mc("attack_damage"), preset(0, 1.0E6, 0, 1.0E9));
        map.put(mc("armor"), preset(0, 1024, 0, 1.0E6));
        map.put(mc("armor_toughness"), preset(0, 1024, 0, 1.0E6));
        map.put(mc("attack_knockback"), preset(0, 64, 0, 256));
        map.put(mc("scale"), preset(0.01, 64, 0.001, 256));
        map.put(mc("step_height"), preset(0, 64, 0, 256));
        map.put(mc("jump_strength"), preset(0, 64, 0, 256));
        map.put(mc("block_interaction_range"), preset(0, 256, 0, 1024));
        map.put(mc("entity_interaction_range"), preset(0, 256, 0, 1024));
        return Collections.unmodifiableMap(map);
    }

    private static Preset preset(double min, double max, double ceilingMin, double ceilingMax) {
        return new Preset(new AttributeRange(min, max), new AttributeRange(ceilingMin, ceilingMax));
    }

    /** Called by the client entrypoint so this common class can tell the render thread apart. */
    public static void setClientThreadCheck(BooleanSupplier check) {
        onClientThread = check;
    }

    /** The range in force for {@code attribute} on the calling thread, or null for vanilla. */
    public static AttributeRange active(Attribute attribute) {
        Map<Attribute, AttributeRange> limits = onClientThread.getAsBoolean() ? clientLimits : serverLimits;
        return limits.get(attribute);
    }

    public static double sanitize(RangedAttribute attribute, double value, double vanillaResult) {
        AttributeRange range = active(attribute);
        return range == null ? vanillaResult : range.clamp(value);
    }

    public static boolean overridable(Identifier id) {
        return !LOCKED.contains(id) && BuiltInRegistries.ATTRIBUTE.getValue(id) instanceof RangedAttribute;
    }

    public static AttributeRange vanilla(RangedAttribute attribute) {
        return new AttributeRange(attribute.getMinValue(), attribute.getMaxValue());
    }

    public static AttributeRange ceiling(Identifier id) {
        Preset preset = PRESETS.get(id);
        return preset != null ? preset.ceiling()
            : new AttributeRange(-AttributeRange.GENERIC_CEILING, AttributeRange.GENERIC_CEILING);
    }

    /** Rebuilds the server-side limits from the config. Returns them by attribute id, for syncing. */
    public static synchronized Map<Identifier, AttributeRange> reloadFromConfig() {
        BetterCommandsConfig.AttributeSettings settings = BetterCommandsConfig.attributes();
        Map<Identifier, AttributeRange> byId = new LinkedHashMap<>();
        Map<Attribute, AttributeRange> byAttribute = new IdentityHashMap<>();
        if (settings.enabled) {
            settings.limits.forEach((key, requested) -> {
                Identifier id = Identifier.tryParse(key);
                if (id == null || requested == null || !overridable(id)) {
                    BetterCommandsMod.LOGGER.warn("Ignoring attribute limit for '{}': unknown or locked attribute", key);
                    return;
                }
                RangedAttribute attribute = (RangedAttribute) BuiltInRegistries.ATTRIBUTE.getValue(id);
                AttributeRange range = AttributeRange.resolve(vanilla(attribute),
                    new AttributeRange(orNaN(requested.min), orNaN(requested.max)), ceiling(id), attribute.getDefaultValue());
                byId.put(id, range);
                byAttribute.put(attribute, range);
            });
        }
        serverLimits = Collections.unmodifiableMap(byAttribute);
        serverLimitsById = Collections.unmodifiableMap(byId);
        return serverLimitsById;
    }

    private static double orNaN(Double value) {
        return value == null ? Double.NaN : value;
    }

    /** The server-side limits as last loaded, by attribute id. */
    public static Map<Identifier, AttributeRange> serverLimitsById() {
        return serverLimitsById;
    }

    /** Installs the limits a server sent; an empty map means vanilla. */
    public static void applyFromServer(Map<Identifier, AttributeRange> limits) {
        Map<Attribute, AttributeRange> byAttribute = new IdentityHashMap<>();
        limits.forEach((id, range) -> {
            Attribute attribute = BuiltInRegistries.ATTRIBUTE.getValue(id);
            if (attribute instanceof RangedAttribute && !LOCKED.contains(id)) {
                byAttribute.put(attribute, range);
            }
        });
        clientLimits = Collections.unmodifiableMap(byAttribute);
    }

    /** Forces every loaded entity to recompute its attributes under the current limits. */
    public static void refresh(Iterable<Entity> entities) {
        for (Entity entity : entities) {
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            for (Holder<Attribute> holder : BuiltInRegistries.ATTRIBUTE.asHolderIdMap()) {
                AttributeInstance instance = living.getAttribute(holder);
                if (instance != null) {
                    ((AttributeInstanceInvoker) instance).bettercommands$setDirty();
                }
            }
            if (living.getHealth() > living.getMaxHealth()) {
                living.setHealth(living.getMaxHealth());
            }
        }
    }

    public static void refresh(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            refresh(level.getAllEntities());
        }
    }

    public static Identifier id(Holder<Attribute> holder) {
        return BuiltInRegistries.ATTRIBUTE.getKey(holder.value());
    }
}
