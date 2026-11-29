package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the buoyancy wobble and in the attacker's look direction of a knockback. */
@Mixin(value = SulfurCube.class, remap = false)
public abstract class SulfurCubeTrigMixin {
    @Redirect(method = "postTravelInFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
    private float vbp$nativeSin(float x) {
        return NativeMth.sin(x);
    }

    @Redirect(method = "knockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeLook(Entity attacker) {
        return NativeMth.lookAngle(attacker);
    }
}
