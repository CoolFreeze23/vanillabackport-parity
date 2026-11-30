package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.QuietGrant;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** DATA-A02: per target of a quiet grant, flush pending progress first, then send the grant in a reset packet. */
@Mixin(targets = "net.minecraft.server.commands.AdvancementCommands$Action")
public abstract class AdvancementActionQuietMixin {
    @Inject(method = "perform(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/Iterable;)I", at = @At("HEAD"))
    private void vbp$before(ServerPlayer player, Iterable<?> advancements, CallbackInfoReturnable<Integer> cir) {
        if (QuietGrant.ACTIVE.get()) {
            QuietGrant.before(player);
        }
    }

    @Inject(method = "perform(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/Iterable;)I", at = @At("RETURN"))
    private void vbp$after(ServerPlayer player, Iterable<?> advancements, CallbackInfoReturnable<Integer> cir) {
        if (QuietGrant.ACTIVE.get()) {
            QuietGrant.after(player);
        }
    }
}
