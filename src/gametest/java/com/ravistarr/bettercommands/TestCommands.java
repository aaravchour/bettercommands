package com.ravistarr.bettercommands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.ContextChain;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.execution.ExecutionContext;
import net.minecraft.network.chat.Component;

/**
 * Command helpers for the game tests. Since 26.4 the server no longer exposes its command dispatcher,
 * and vanilla arguments such as entity selectors only parse through the server's own pipeline.
 */
public final class TestCommands implements ModInitializer {
    private static volatile CommandDispatcher<CommandSourceStack> dispatcher;

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((d, context, selection) -> dispatcher = d);
    }

    /** The command tree as registered, for checking its structure. */
    public static CommandDispatcher<CommandSourceStack> dispatcher() {
        if (dispatcher == null) {
            throw new IllegalStateException("Commands have not been registered yet");
        }
        return dispatcher;
    }

    /**
     * Runs {@code command} the way the server runs a typed command and returns its result.
     *
     * @throws CommandSyntaxException if it does not parse, the source lacks permission, or the command fails
     */
    public static int execute(CommandSourceStack source, String command) throws CommandSyntaxException {
        Commands commands = source.getServer().getCommands();
        ContextChain<CommandSourceStack> chain = commands.parseBox().parse(command, ParseContext.of(source)).unpack();
        int[] result = {0};
        boolean[] success = {false};
        // The command's result is reported to the source's callback, not to the one passed to the queue.
        CommandSourceStack capturing = source.withCallback((ok, value) -> {
            success[0] = ok;
            result[0] = value;
        });
        Commands.executeCommandInContext(capturing, context -> ExecutionContext.queueInitialCommandExecution(
            context, command, chain, capturing, CommandResultCallback.EMPTY));
        if (!success[0]) {
            throw new SimpleCommandExceptionType(Component.literal("Command failed: " + command)).create();
        }
        return result[0];
    }
}
