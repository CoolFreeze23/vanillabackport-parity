package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.QuietGrant;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.AdvancementCommands;
import org.spongepowered.asm.mixin.Mixin;

/**
 * DATA-A02: marks the {@code grant <targets> everything} command (its executes lambda, {@code lambda$register$10} in
 * the 1.21.1 jar: the GRANT + getAllAdvancements one) so {@link AdvancementActionQuietMixin} sends that grant quietly.
 */
@Mixin(AdvancementCommands.class)
public abstract class AdvancementCommandsQuietMixin {
    @WrapMethod(method = "lambda$register$10(Lcom/mojang/brigadier/context/CommandContext;)I")
    private static int vbp$quietEverything(CommandContext<CommandSourceStack> context, Operation<Integer> original) {
        if (!ParityConfig.on(ParityConfig.NATIVE_GRANT_EVERYTHING_QUIET)) {
            return original.call(context);
        }
        boolean previous = QuietGrant.ACTIVE.get();
        QuietGrant.ACTIVE.set(true);
        try {
            return original.call(context);
        } finally {
            QuietGrant.ACTIVE.set(previous);
        }
    }
}
