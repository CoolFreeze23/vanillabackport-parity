package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.NativeRiding;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ENG-D01: passengers loaded with their vehicle mount silently (native EntityType.loadEntityRecursive). */
@Mixin(EntityType.class)
public abstract class EntityTypeSilentMountMixin {
    @WrapOperation(method = "lambda$loadEntityRecursive$7", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private static boolean vbp$silentMount(Entity rider, Entity vehicle, boolean force, Operation<Boolean> original) {
        return NativeRiding.silently(() -> original.call(rider, vehicle, force));
    }
}
