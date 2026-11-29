package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.NativeConversion;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native shearing converts the mooshroom with {@code ConversionParams.single(this, false, false)}; the cow does not
 * take over the health of the mooshroom. 1.21.1 copies position, health, body yaw, name, persistence and
 * invulnerability by hand.
 */
@Mixin(MushroomCow.class)
public abstract class MushroomCowConversionMixin {
    @WrapOperation(method = "shear", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/event/EventHooks;onLivingConvert(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void vbp$nativeConversion(LivingEntity from, LivingEntity to, Operation<Void> original) {
        if (NativeConversion.enabled() && from instanceof Mob mob && to instanceof Mob converted) {
            NativeConversion.single(mob, converted, false, false);
        }
        original.call(from, to);
    }

    @WrapWithCondition(method = "shear", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Cow;setHealth(F)V"))
    private boolean vbp$noHealthCopy(Cow cow, float health) {
        return !NativeConversion.enabled();
    }
}
