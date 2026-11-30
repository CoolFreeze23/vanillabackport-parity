package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.NativeRiding;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ENG-D01: spider jockeys mount silently (native Spider.finalizeSpawn). */
@Mixin(Spider.class)
public abstract class SpiderSilentMountMixin {
    @WrapOperation(method = "finalizeSpawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Skeleton;startRiding(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean vbp$silentMount(Skeleton rider, Entity vehicle, Operation<Boolean> original) {
        return NativeRiding.silently(() -> original.call(rider, vehicle));
    }
}
