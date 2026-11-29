package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.SetPlayerIdleTimeoutCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-33: native {@code /setidletimeout 0} reports {@code commands.setidletimeout.success.disabled}. */
@Mixin(SetPlayerIdleTimeoutCommand.class)
public abstract class IdleTimeoutMessageMixin {
    @Inject(method = "setIdleTimeout", at = @At("HEAD"), cancellable = true)
    private static void vbp$disabledMessage(CommandSourceStack source, int time, CallbackInfoReturnable<Integer> cir) {
        if (ParityConfig.NATIVE_COMMAND_MESSAGES.get() && time <= 0) {
            source.getServer().setPlayerIdleTimeout(time);
            source.sendSuccess(() -> Component.translatable("commands.setidletimeout.success.disabled"), true);
            cir.setReturnValue(time);
        }
    }
}
