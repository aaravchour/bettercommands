package com.ravistarr.bettercommands;

import com.mojang.serialization.JsonOps;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.enchant.EnchantedLootMath;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.item.enchantment.effects.*;
import net.minecraft.world.level.GameType;
import java.lang.reflect.*;

public class EnchantmentScalingTests {
    private Holder<Enchantment> enchantment(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
    private ItemStack item(GameTestHelper h, Item item, ResourceKey<Enchantment> key, int level) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(enchantment(h, key), level);
        return stack;
    }
    private void check(GameTestHelper h, boolean value, String message) { h.assertTrue(value, message); }

    @GameTest
    public void allEnchantmentsRoundTripAtIntegerMax(GameTestHelper h) {
        var registry = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var ops = h.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        registry.listElements().forEach(enchantment -> {
            var mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            mutable.set(enchantment, Integer.MAX_VALUE);
            var value = mutable.toImmutable();
            var encoded = ItemEnchantments.CODEC.encodeStart(ops, value).getOrThrow();
            var decoded = ItemEnchantments.CODEC.parse(ops, encoded).getOrThrow();
            check(h, decoded.getLevel(enchantment) == Integer.MAX_VALUE, "Lost level for " + enchantment);
            var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), h.getLevel().registryAccess());
            try {
                ItemEnchantments.STREAM_CODEC.encode(buffer, value);
                check(h, ItemEnchantments.STREAM_CODEC.decode(buffer).getLevel(enchantment) == Integer.MAX_VALUE, "Network codec lost level");
            } finally { buffer.release(); }
            mutable.set(enchantment, 1);
            mutable.upgrade(enchantment, Integer.MAX_VALUE);
            check(h, mutable.toImmutable().getLevel(enchantment) == Integer.MAX_VALUE, "Upgrade lost level");
        });
        h.succeed();
    }

    @GameTest
    public void formulasPreserveVanillaAndAvoidOverflow(GameTestHelper h) {
        var square = new LevelBasedValue.LevelsSquared(1);
        check(h, square.calculate(5) == 26, "Vanilla Efficiency changed");
        check(h, square.calculate(46341) > square.calculate(46340), "Efficiency wraps at 46341");
        check(h, Float.isFinite(square.calculate(Integer.MAX_VALUE)) && square.calculate(Integer.MAX_VALUE) > 1e18, "Extreme Efficiency invalid");
        var probability = new LevelBasedValue.Clamped(LevelBasedValue.perLevel(0.15f), 0, 1);
        check(h, probability.calculate(1000) == 1, "Probability clamp was removed");
        var exponent = new LevelBasedValue.Exponent(LevelBasedValue.constant(2), LevelBasedValue.perLevel(1));
        check(h, Float.isFinite(exponent.calculate(Integer.MAX_VALUE)), "Exponent became infinite");
        h.succeed();
    }

    @GameTest
    public void protectionKeepsImproving(GameTestHelper h) {
        check(h, Math.abs(CombatRules.getDamageAfterMagicAbsorb(100, 20) - 20) < 0.001, "Normal protection changed");
        check(h, CombatRules.getDamageAfterMagicAbsorb(100, 40) == 10, "Protection still capped");
        float extreme = CombatRules.getDamageAfterMagicAbsorb(100, Integer.MAX_VALUE);
        check(h, extreme >= 0 && extreme < 0.001, "Extreme protection inverted damage");
        h.succeed();
    }

    @GameTest
    public void attributesOnlyExtendEnchantmentEffects(GameTestHelper h) {
        var efficiency = new AttributeInstance(Attributes.MINING_EFFICIENCY, a -> {});
        efficiency.addTransientModifier(new AttributeModifier(Identifier.parse("test:ordinary"), 1000000, AttributeModifier.Operation.ADD_VALUE));
        check(h, efficiency.getValue() == 1024, "Ordinary attribute cap removed");
        efficiency.removeModifiers();
        var effect = new EnchantmentAttributeEffect(Identifier.parse("test:modded_efficiency"), Attributes.MINING_EFFICIENCY,
                new LevelBasedValue.LevelsSquared(1), AttributeModifier.Operation.ADD_VALUE);
        efficiency.addTransientModifier(effect.getModifier(100000, EquipmentSlot.MAINHAND));
        check(h, efficiency.getValue() > 1e9, "Modded standard effect still capped");
        var armorEffect = new EnchantmentAttributeEffect(Identifier.parse("test:armor"), Attributes.ARMOR,
                LevelBasedValue.perLevel(100), AttributeModifier.Operation.ADD_VALUE);
        // The enchantment module alone must not widen armor; caps belong to the /attribute module.
        var attributeSettings = com.ravistarr.bettercommands.config.BetterCommandsConfig.attributes();
        boolean attributeLimitsWereOn = attributeSettings.enabled;
        var server = h.getLevel().getServer();
        try {
            attributeSettings.enabled = false;
            com.ravistarr.bettercommands.attribute.AttributeSync.apply(server);
            var armor = new AttributeInstance(Attributes.ARMOR, a -> {});
            armor.addTransientModifier(armorEffect.getModifier(100, EquipmentSlot.CHEST));
            check(h, armor.getValue() == 30, "Enchantments changed the vanilla armor range");

            attributeSettings.enabled = true;
            com.ravistarr.bettercommands.attribute.AttributeSync.apply(server);
            var limited = new AttributeInstance(Attributes.ARMOR, a -> {});
            limited.addTransientModifier(armorEffect.getModifier(100, EquipmentSlot.CHEST));
            var range = com.ravistarr.bettercommands.attribute.AttributeLimits.serverLimitsById()
                    .get(Identifier.withDefaultNamespace("armor"));
            check(h, range == null ? limited.getValue() == 30 : limited.getValue() == range.max(),
                    "Armor did not follow the /attribute limit");
        } finally {
            attributeSettings.enabled = attributeLimitsWereOn;
            com.ravistarr.bettercommands.attribute.AttributeSync.apply(server);
        }
        h.succeed();
    }

    @GameTest
    public void quickChargeNeverHasInvalidDuration(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        check(h, CrossbowItem.getChargeDuration(item(h, Items.CROSSBOW, Enchantments.QUICK_CHARGE, 3), player) == 10, "Normal charge changed");
        for (int level : new int[]{5, 100, Integer.MAX_VALUE}) {
            check(h, CrossbowItem.getChargeDuration(item(h, Items.CROSSBOW, Enchantments.QUICK_CHARGE, level), player) == 1, "Invalid high-level charge");
        }
        h.succeed();
    }

    @GameTest
    public void mendingAndMultishotScale(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        check(h, EnchantmentHelper.modifyDurabilityToRepairFromXp(h.getLevel(), item(h, Items.DIAMOND_PICKAXE, Enchantments.MENDING, 1), 3) == 6, "Mending I changed");
        check(h, EnchantmentHelper.modifyDurabilityToRepairFromXp(h.getLevel(), item(h, Items.DIAMOND_PICKAXE, Enchantments.MENDING, 10), 3) == 60, "Mending X did not scale");
        check(h, EnchantmentHelper.processProjectileCount(h.getLevel(), item(h, Items.CROSSBOW, Enchantments.MULTISHOT, 10), player, 1) == 21, "Multishot did not scale");
        check(h, EnchantmentHelper.processProjectileCount(h.getLevel(), item(h, Items.CROSSBOW, Enchantments.MULTISHOT, Integer.MAX_VALUE), player, 1)
                == BetterCommandsConfig.enchantments().projectileLimit(), "Projectile budget not enforced");
        h.succeed();
    }

    @GameTest
    public void numericConstantsScaleAndBinaryEffectsStayBinary(GameTestHelper h) {
        var flame = enchantment(h, Enchantments.FLAME).value().getEffects(EnchantmentEffectComponents.PROJECTILE_SPAWNED);
        var ignite = (Ignite) flame.getFirst().effect();
        check(h, ignite.duration().calculate(10) == 1000, "Flame duration did not scale");
        var thorns = enchantment(h, Enchantments.THORNS).value().getEffects(EnchantmentEffectComponents.POST_ATTACK);
        var damage = (DamageEntity) ((AllOf.EntityEffects) thorns.getFirst().effect()).effects().getFirst();
        check(h, damage.maxDamage().calculate(3) == 5 && damage.maxDamage().calculate(10) == 12, "Thorns damage did not scale");
        ItemStack infinity = item(h, Items.BOW, Enchantments.INFINITY, Integer.MAX_VALUE);
        check(h, EnchantmentHelper.processAmmoUse(h.getLevel(), infinity, new ItemStack(Items.ARROW), 1) == 0, "Infinity changed");
        h.succeed();
    }

    @GameTest
    public void extremeFortuneSamplingIsBounded(GameTestHelper h) {
        int limit = BetterCommandsConfig.enchantments().enchantedDropLimit();
        int count = EnchantedLootMath.binomial(RandomSource.create(42), 1, Integer.MAX_VALUE, 0.5, limit);
        check(h, count == limit, "Large binomial count wrong");
        count = EnchantedLootMath.binomial(RandomSource.create(42), 1, Integer.MAX_VALUE, 0, limit);
        check(h, count == 1, "Zero chance created items");
        long random = EnchantedLootMath.nextLong(RandomSource.create(42), (long) Integer.MAX_VALUE + 2);
        check(h, random >= 0 && random < (long) Integer.MAX_VALUE + 2, "Random bound overflowed");
        h.succeed();
    }

    @GameTest
    public void highPiercingSurvivesByteBoundary(GameTestHelper h) throws Exception {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var arrow = new Arrow(h.getLevel(), player, new ItemStack(Items.ARROW), item(h, Items.CROSSBOW, Enchantments.PIERCING, 256));
        check(h, arrow.getPierceLevel() == 127, "Piercing marker wrapped");
        Field full = arrow.getClass().getSuperclass().getDeclaredField("bettercommands$piercing");
        full.setAccessible(true);
        check(h, full.getInt(arrow) == 256, "Full piercing level lost");
        // Also load and exercise the trident mixin in the dedicated server environment.
        var trident = new ThrownTrident(h.getLevel(), player, item(h, Items.TRIDENT, Enchantments.LOYALTY, Integer.MAX_VALUE));
        trident.setNoPhysics(true);
        trident.tick();
        check(h, Double.isFinite(trident.getX()) && Double.isFinite(trident.getY()), "Loyalty produced invalid position");
        h.succeed();
    }
    @GameTest
    public void lureProgressesAtExtremeLevels(GameTestHelper h) throws Exception {
        var hook = new net.minecraft.world.entity.projectile.FishingHook(h.makeMockPlayer(GameType.SURVIVAL), h.getLevel(), 0, Integer.MAX_VALUE);
        Method catching = hook.getClass().getDeclaredMethod("catchingFish", net.minecraft.core.BlockPos.class);
        catching.setAccessible(true);
        catching.invoke(hook, net.minecraft.core.BlockPos.containing(hook.position()));
        Field wait = hook.getClass().getDeclaredField("timeUntilLured");
        wait.setAccessible(true);
        check(h, wait.getInt(hook) == 1, "Lure rerolls forever instead of progressing");
        h.succeed();
    }

    @GameTest
    public void piercingCollisionAndSaveRetainFullLevel(GameTestHelper h) throws Exception {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var arrow = new Arrow(h.getLevel(), player, new ItemStack(Items.ARROW), item(h, Items.CROSSBOW, Enchantments.PIERCING, 256));
        var base = net.minecraft.world.entity.projectile.arrow.AbstractArrow.class;
        var ids = new it.unimi.dsi.fastutil.ints.IntOpenHashSet();
        for (int i = 0; i < 200; i++) ids.add(-i - 1);
        Field ignored = base.getDeclaredField("piercingIgnoreEntityIds");
        ignored.setAccessible(true);
        ignored.set(arrow, ids);
        Method hit = base.getDeclaredMethod("onHitEntity", net.minecraft.world.phys.EntityHitResult.class);
        hit.setAccessible(true);
        var victim = h.spawn(EntityTypes.COW, 2, 2, 2);
        hit.invoke(arrow, new net.minecraft.world.phys.EntityHitResult(victim));
        check(h, !arrow.isRemoved(), "Piercing stopped at the byte boundary");
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess());
        Method save = base.getDeclaredMethod("addAdditionalSaveData", net.minecraft.world.level.storage.ValueOutput.class);
        save.setAccessible(true);
        save.invoke(arrow, output);
        var loaded = new Arrow(h.getLevel(), player, new ItemStack(Items.ARROW), null);
        Method load = base.getDeclaredMethod("readAdditionalSaveData", net.minecraft.world.level.storage.ValueInput.class);
        load.setAccessible(true);
        load.invoke(loaded, net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess(), output.buildResult()));
        Field full = base.getDeclaredField("bettercommands$piercing");
        full.setAccessible(true);
        check(h, full.getInt(loaded) == 256, "Piercing lost after save/reload");
        h.succeed();
    }

    @GameTest
    public void flameActuallyIgnitesVictimsLonger(GameTestHelper h) throws Exception {
        var arrow = new Arrow(h.getLevel(), h.makeMockPlayer(GameType.SURVIVAL), new ItemStack(Items.ARROW), item(h, Items.BOW, Enchantments.FLAME, 10));
        arrow.igniteForSeconds(1000);
        var victim = h.spawn(EntityTypes.COW, 2, 2, 2);
        Method hit = net.minecraft.world.entity.projectile.arrow.AbstractArrow.class.getDeclaredMethod("onHitEntity", net.minecraft.world.phys.EntityHitResult.class);
        hit.setAccessible(true);
        hit.invoke(arrow, new net.minecraft.world.phys.EntityHitResult(victim));
        check(h, victim.getRemainingFireTicks() == 1000, "Flame hit remains fixed at five seconds");
        h.succeed();
    }

    @GameTest
    public void frostWalkerReachesBeyondSixteenBlocks(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var center = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
        var water = center.offset(20, -1, 0);
        h.getLevel().setBlockAndUpdate(water, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
        h.getLevel().setBlockAndUpdate(water.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        var effect = (ReplaceDisk) enchantment(h, Enchantments.FROST_WALKER).value().getEffects(EnchantmentEffectComponents.LOCATION_CHANGED).getFirst().effect();
        effect.apply(h.getLevel(), 30, new EnchantedItemInUse(new ItemStack(Items.DIAMOND_BOOTS), EquipmentSlot.FEET, player), player,
                net.minecraft.world.phys.Vec3.atBottomCenterOf(center));
        check(h, h.getLevel().getBlockState(water).is(net.minecraft.world.level.block.Blocks.FROSTED_ICE), "Frost Walker radius still capped");
        h.getLevel().setBlockAndUpdate(water, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest
    public void vanillaLootFunctionsHandleIntegerMax(GameTestHelper h) {
        var fortune = enchantment(h, Enchantments.FORTUNE);
        var tool = item(h, Items.DIAMOND_PICKAXE, Enchantments.FORTUNE, Integer.MAX_VALUE);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, tool)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.FISHING);
        var context = new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(java.util.Optional.empty());
        var formulas = java.util.List.of(
                net.minecraft.world.level.storage.loot.functions.ApplyBonusCount.addOreBonusCount(fortune).build(),
                net.minecraft.world.level.storage.loot.functions.ApplyBonusCount.addUniformBonusCount(fortune, 2).build(),
                net.minecraft.world.level.storage.loot.functions.ApplyBonusCount.addBonusBinomialDistributionCount(fortune, 0.5f, 3).build());
        for (var formula : formulas) {
            int count = formula.apply(new ItemStack(Items.DIAMOND), context).getCount();
            check(h, count >= 1 && count <= BetterCommandsConfig.enchantments().enchantedDropLimit(), "Fortune count overflowed");
        }
        h.succeed();
    }

    @GameTest
    public void unbreakingArmorImprovesBeyondFortyPercent(GameTestHelper h) {
        var armorEffect = (RemoveBinomial) enchantment(h, Enchantments.UNBREAKING).value().getEffects(EnchantmentEffectComponents.ITEM_DAMAGE).getFirst().effect();
        check(h, Math.abs(armorEffect.chance().calculate(3) - 0.3) < 0.000001, "Unbreaking III changed");
        check(h, armorEffect.chance().calculate(100) > 0.97, "Armor retains sixty percent damage floor");
        check(h, armorEffect.process(Integer.MAX_VALUE, RandomSource.create(1), Integer.MAX_VALUE) == 0, "Extreme Unbreaking fails or loops");
        h.succeed();
    }

    @GameTest
    public void enchantCommandAcceptsIntegerMax(GameTestHelper h) throws Exception {
        var player = h.makeMockServerPlayerInLevel();
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        var source = player.createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
        int result = TestCommands.execute(source, "enchant @s minecraft:sharpness 2147483647");
        check(h, result == 1 && EnchantmentHelper.getItemEnchantmentLevel(enchantment(h, Enchantments.SHARPNESS), player.getMainHandItem()) == Integer.MAX_VALUE,
                "Command still rejects maximum level");
        h.succeed();
    }

    @GameTest
    public void largeLuckCannotOverflowLootWeights(GameTestHelper h) {
        var pool = net.minecraft.world.level.storage.loot.LootPool.lootPool()
                .setRolls(net.minecraft.core.Holder.<net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider>direct(new net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue(1)))
                .add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(Items.DIAMOND).setQuality(1))
                .add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(Items.EMERALD).setQuality(1)).build();
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel()).withLuck(Integer.MAX_VALUE)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY);
        var context = new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(java.util.Optional.empty());
        var results = new java.util.ArrayList<ItemStack>();
        pool.addRandomItems(results::add, context);
        check(h, results.size() == 1 && !results.getFirst().isEmpty(), "Luck overflowed total loot weight");
        h.succeed();
    }
}
