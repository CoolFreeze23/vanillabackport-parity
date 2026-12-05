package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.OpCommand;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-09 (1): /op names each player it made an operator, not the first target every time. */
@Mixin(OpCommand.class)
public abstract class OpCommandMixin {
    @Shadow
    @Final
    private static SimpleCommandExceptionType ERROR_ALREADY_OP;

    @Inject(method = "opPlayers", at = @At("HEAD"), cancellable = true)
    private static void vbp$eachName(CommandSourceStack source, Collection<GameProfile> profiles, CallbackInfoReturnable<Integer> cir)
        throws CommandSyntaxException {
        if (!ParityConfig.on(ParityConfig.NATIVE_COMMAND_MESSAGES)) {
            return;
        }
        PlayerList list = source.getServer().getPlayerList();
        int count = 0;
        for (GameProfile profile : profiles) {
            if (!list.isOp(profile)) {
                list.op(profile);
                count++;
                source.sendSuccess(() -> Component.translatable("commands.op.success", profile.getName()), true);
            }
        }
        if (count == 0) {
            throw ERROR_ALREADY_OP.create();
        }
        cir.setReturnValue(count);
    }
}
