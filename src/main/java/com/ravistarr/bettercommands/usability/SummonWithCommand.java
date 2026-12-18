package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.SummonCommand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** {@code /summon <entity> [pos] with <options>}, merged into vanilla's /summon. */
public final class SummonWithCommand {
    private SummonWithCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("summon")
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
            .then(argument("entity", ResourceArgument.resource(Registries.ENTITY_TYPE))
                .then(with(ctx -> ctx.getSource().getPosition()))
                .then(argument("pos", Vec3Argument.vec3())
                    .then(with(ctx -> Vec3Argument.getVec3(ctx, "pos"))))));
    }

    private interface Position {
        Vec3 get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> with(Position position) {
        return literal("with").then(argument("options", StringArgument.greedyString())
            .suggests(SuggestionProviders.serverOnly((server, context, builder) -> SummonOptions.suggest(context, builder)))
            .executes(ctx -> summon(ctx, position.get(ctx))));
    }

    private static int summon(CommandContext<CommandSourceStack> ctx, Vec3 pos) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Holder.Reference<EntityType<?>> type = ResourceArgument.getSummonableEntityType(ctx, "entity");
        int start = ctx.getNodes().stream().filter(node -> node.getNode().getName().equals("options"))
            .findFirst().orElseThrow().getRange().getStart();
        String input = ctx.getInput();
        List<SummonOptions.Option> options = SummonOptions.parse(input, start);
        int count = SummonOptions.count(options, input);
        Entity last = null;
        for (int i = 0; i < count; i++) {
            Entity entity = SummonCommand.createEntity(source, type, pos, new CompoundTag(), true);
            try {
                SummonOptions.apply(entity, options, input, source.getServer().registryAccess());
            } catch (CommandSyntaxException e) {
                entity.discard();
                throw e;
            }
            last = entity;
        }
        Entity shown = last;
        if (count == 1) {
            source.sendSuccess(() -> Component.translatable("commands.summon.success", shown.getDisplayName()), true);
        } else {
            source.sendSuccess(() -> Component.literal("Summoned " + count + " × ").append(shown.getType().getDescription()), true);
        }
        return count;
    }
}
