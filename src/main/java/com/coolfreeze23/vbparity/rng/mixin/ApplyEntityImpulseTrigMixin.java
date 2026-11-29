package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.items.enchantment.effects.ApplyEntityImpulse;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the apply_entity_impulse look direction (lunge). */
@Mixin(value = ApplyEntityImpulse.class, remap = false)
public abstract class ApplyEntityImpulseTrigMixin {
    @Redirect(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeLook(Entity entity) {
        return NativeMth.lookAngle(entity);
    }
}
