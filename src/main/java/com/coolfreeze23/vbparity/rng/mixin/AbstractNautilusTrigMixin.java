package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.AbstractNautilus;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the ridden input, the bubble direction and the dash direction. */
@Mixin(value = AbstractNautilus.class, remap = false)
public abstract class AbstractNautilusTrigMixin {
    @Redirect(method = "getRiddenInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private float vbp$nativeSin(float x) {
        return NativeMth.sin(x);
    }

    @Redirect(method = "getRiddenInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;cos(F)F"))
    private float vbp$nativeCos(float x) {
        return NativeMth.cos(x);
    }

    @Redirect(method = "spawnBubbles", at = @At(value = "INVOKE", target = "calculateViewVector(FF)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeViewVector(AbstractNautilus self, float xRot, float yRot) {
        return NativeMth.calculateViewVector(xRot, yRot);
    }

    @Redirect(method = "executeRidersJump", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeLook(Player player) {
        return NativeMth.lookAngle(player);
    }
}
