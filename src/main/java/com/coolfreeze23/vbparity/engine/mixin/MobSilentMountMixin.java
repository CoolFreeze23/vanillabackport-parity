package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.NativeRiding;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ENG-D01: a converted mob re-mounts its old vehicle silently (native ConversionType.SINGLE). */
@Mixin(Mob.class)
public abstract class MobSilentMountMixin {
    @WrapOperation(method = "convertTo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean vbp$silentMount(Mob rider, Entity vehicle, boolean force, Operation<Boolean> original) {
        return NativeRiding.silently(() -> original.call(rider, vehicle, force));
    }
}
