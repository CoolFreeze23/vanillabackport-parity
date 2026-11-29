package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.components.KineticWeapon;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the attacker's look direction of a kinetic (spear) hit. */
@Mixin(value = KineticWeapon.class, remap = false)
public abstract class KineticWeaponTrigMixin {
    @Redirect(method = "damageEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeLook(LivingEntity attacker) {
        return NativeMth.lookAngle(attacker);
    }
}
