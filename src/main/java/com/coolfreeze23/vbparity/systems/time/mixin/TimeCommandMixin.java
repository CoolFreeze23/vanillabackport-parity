package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.NativeTimeCommand;
import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.TimeCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the native port of this command instead of the 1.21.1 one while its switch is on (read on each (re)load). */
@Mixin(TimeCommand.class)
public abstract class TimeCommandMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void vbp$registerNative(CommandDispatcher<CommandSourceStack> dispatcher, CallbackInfo ci) {
        if (ServerClocks.enabled()) {
            NativeTimeCommand.register(dispatcher);
            ci.cancel();
        }
    }
}
