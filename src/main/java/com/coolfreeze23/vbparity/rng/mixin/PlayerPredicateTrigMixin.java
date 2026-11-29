package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.predicates.PlayerPredicate;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the player predicate's looking_at view vector. */
@Mixin(value = PlayerPredicate.class, remap = false)
public abstract class PlayerPredicateTrigMixin {
    @Redirect(method = "matches", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeView(ServerPlayer player, float a) {
        return NativeMth.viewVector(player, a);
    }
}
