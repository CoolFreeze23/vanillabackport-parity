package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-A01: {@code stepping_on} only matches an entity that is on the ground, as native {@code SteppingOnPredicate}
 * ({@code if (!entity.onGround()) return false}). The second {@code LocationPredicate.matches} call of
 * {@code EntityPredicate.matches} is the stepping-on test (0 = located, 2 = affects_movement; checked in the bytecode).
 */
@Mixin(EntityPredicate.class)
public abstract class SteppingOnGroundMixin {
    @WrapOperation(method = "matches(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/LocationPredicate;matches(Lnet/minecraft/server/level/ServerLevel;DDD)Z", ordinal = 1))
    private boolean vbp$onGround(LocationPredicate predicate, ServerLevel level, double x, double y, double z, Operation<Boolean> original,
                                 @Local(argsOnly = true) Entity entity) {
        if (ParityConfig.on(ParityConfig.NATIVE_STEPPING_ON_GROUND) && !entity.onGround()) {
            return false;
        }
        return original.call(predicate, level, x, y, z);
    }
}
