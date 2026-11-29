package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.NativeConversion;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.frog.Tadpole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native tadpole growth converts with {@code ConversionParams.single(this, false, false)} before the frog runs
 * {@code finalizeSpawn}, and adds only the frog (passengers moved onto it are already in the level).
 */
@Mixin(Tadpole.class)
public abstract class TadpoleConversionMixin {
    @WrapOperation(method = "ageUp()V", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/event/EventHooks;onLivingConvert(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void vbp$nativeConversion(LivingEntity from, LivingEntity to, Operation<Void> original) {
        if (NativeConversion.enabled() && from instanceof Mob mob && to instanceof Mob converted) {
            NativeConversion.single(mob, converted, false, false);
        }
        original.call(from, to);
    }

    @WrapOperation(method = "ageUp()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void vbp$addOnlyTheFrog(ServerLevel level, Entity frog, Operation<Void> original) {
        if (NativeConversion.enabled()) {
            level.addFreshEntity(frog);
        } else {
            original.call(level, frog);
        }
    }
}
