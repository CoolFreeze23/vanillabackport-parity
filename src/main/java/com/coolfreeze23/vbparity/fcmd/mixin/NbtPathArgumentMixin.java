package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.NbtPathArgument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-09 (7): an empty object key in an NBT path (a quoted {@code ""}) is an invalid node, as in the current game. */
@Mixin(NbtPathArgument.class)
public abstract class NbtPathArgumentMixin {
    @Inject(method = "readObjectNode", at = @At("HEAD"))
    private static void vbp$emptyName(StringReader reader, String name, CallbackInfoReturnable<?> cir) throws CommandSyntaxException {
        if (name.isEmpty() && ParityConfig.on(ParityConfig.NATIVE_COMMAND_MESSAGES)) {
            throw NbtPathArgument.ERROR_INVALID_NODE.createWithContext(reader);
        }
    }
}
