package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.SpectateCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-33: native {@code /spectate} refuses entities the client never tracks ({@code clientTrackingRange() == 0}, e.g. markers). */
@Mixin(SpectateCommand.class)
public abstract class SpectateMixin {
    @Unique
    private static final DynamicCommandExceptionType VBP_CANNOT_SPECTATE = new DynamicCommandExceptionType(
        s -> Component.translatableEscape("commands.spectate.cannot_spectate", s));

    @Inject(method = "spectate", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setCamera(Lnet/minecraft/world/entity/Entity;)V"))
    private static void vbp$cannotSpectate(CommandSourceStack source, Entity target, ServerPlayer player, CallbackInfoReturnable<Integer> cir)
        throws CommandSyntaxException {
        if (ParityConfig.NATIVE_COMMAND_MESSAGES.get() && target != null && target.getType().clientTrackingRange() == 0) {
            throw VBP_CANNOT_SPECTATE.create(target.getDisplayName());
        }
    }
}
