package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.StopwatchCommand;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import java.util.Collection;
import java.util.Collections;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.RangeArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.ExecuteCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-20: native {@code execute if|unless stopwatch <id> <range>} (ExecuteCommand.addConditionals / checkStopwatch). */
@Mixin(ExecuteCommand.class)
public abstract class ExecuteStopwatchMixin {
    @Unique
    private static final SimpleCommandExceptionType VBP_CONDITIONAL_FAILED = new SimpleCommandExceptionType(
        Component.translatable("commands.execute.conditional.fail"));

    @Inject(method = "addConditionals", at = @At("RETURN"))
    private static void vbp$addStopwatch(CommandNode<CommandSourceStack> root, LiteralArgumentBuilder<CommandSourceStack> literal, boolean expected,
                                         CommandBuildContext context, CallbackInfoReturnable<ArgumentBuilder<CommandSourceStack, ?>> cir) {
        cir.getReturnValue().then(Commands.literal("stopwatch").requires(s -> ParityConfig.NATIVE_COMMANDS.get())
            .then(Commands.argument("id", ResourceLocationArgument.id()).suggests(StopwatchCommand.SUGGEST_STOPWATCHES)
                .then(Commands.argument("range", RangeArgument.floatRange())
                    .fork(root, c -> vbp$expect(c, expected, vbp$check(c)))
                    .executes(c -> {
                        if (expected == vbp$check(c)) {
                            c.getSource().sendSuccess(() -> Component.translatable("commands.execute.conditional.pass"), false);
                            return 1;
                        }
                        throw VBP_CONDITIONAL_FAILED.create();
                    }))));
    }

    @Unique
    private static boolean vbp$check(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return StopwatchCommand.checkStopwatch(c.getSource().getServer(), ResourceLocationArgument.getId(c, "id"),
            RangeArgument.Floats.getRange(c, "range"));
    }

    @Unique
    private static Collection<CommandSourceStack> vbp$expect(CommandContext<CommandSourceStack> c, boolean expected, boolean actual) {
        return expected == actual ? Collections.singleton(c.getSource()) : Collections.emptyList();
    }
}
