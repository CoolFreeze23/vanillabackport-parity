package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.NativeSetBlockCommand;
import com.coolfreeze23.vbparity.systems.time.NativeBlockPlacement;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.SetBlockCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the native port of this command instead of the 1.21.1 one while its switch is on (read on each (re)load). */
@Mixin(SetBlockCommand.class)
public abstract class SetBlockCommandMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void vbp$registerNative(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context, CallbackInfo ci) {
        if (NativeBlockPlacement.enabled()) {
            NativeSetBlockCommand.register(dispatcher, context);
            ci.cancel();
        }
    }
}
