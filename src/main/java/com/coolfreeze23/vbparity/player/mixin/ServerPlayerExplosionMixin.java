package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-MV07 (b): an explosion that is not a wind charge keeps a player's existing wind-charge / mace fall protection (its
 * impact point stays, only the grace time goes to 0), as the current game's setIgnoreFallDamageFromCurrentImpulse(false)
 * does. 1.21.1 cancelled the protection and moved the impact point.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerExplosionMixin {
    @Inject(method = "onExplosionHit", at = @At("HEAD"))
    private void vbp$rememberProtection(@Nullable Entity cause, CallbackInfo ci, @Share("kept") LocalRef<Vec3> kept) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        boolean windCharge = cause != null && cause.getType() == EntityType.WIND_CHARGE;
        if (ParityConfig.NATIVE_PLAYER_IMPULSE_CONTEXT.get() && !windCharge && self.isIgnoringFallDamageFromCurrentImpulse()) {
            kept.set(self.currentImpulseImpactPos);
        }
    }

    @Inject(method = "onExplosionHit", at = @At("TAIL"))
    private void vbp$keepProtection(@Nullable Entity cause, CallbackInfo ci, @Share("kept") LocalRef<Vec3> kept) {
        Vec3 pos = kept.get();
        if (pos != null) {
            ServerPlayer self = (ServerPlayer) (Object) this;
            self.currentImpulseImpactPos = pos;
            ((PlayerImpulseAccessor) self).vbp$setIgnoreFall(true);
            ((PlayerImpulseAccessor) self).vbp$setGraceTime(0);
        }
    }
}
