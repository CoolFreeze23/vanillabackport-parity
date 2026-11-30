package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.NativeRiding;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Strider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ENG-D01: strider jockeys mount silently (native Strider.spawnJockey). */
@Mixin(Strider.class)
public abstract class StriderSilentMountMixin {
    @WrapOperation(method = "spawnJockey", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean vbp$silentMount(Mob rider, Entity vehicle, boolean force, Operation<Boolean> original) {
        return NativeRiding.silently(() -> original.call(rider, vehicle, force));
    }
}
