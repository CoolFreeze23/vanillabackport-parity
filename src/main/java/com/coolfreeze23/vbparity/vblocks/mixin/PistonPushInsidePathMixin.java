package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VBLK-X01: native PistonMovingBlockEntity.moveEntityByPiston applies the push's inside-block effects at once
 * (applyEffectsFromBlocks(previous, current)) and drops the push from the tick's recorded movements.
 */
@Mixin(PistonMovingBlockEntity.class)
public abstract class PistonPushInsidePathMixin {
    @WrapOperation(method = "moveEntityByPiston", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private static void vbp$pushEffects(Entity entity, MoverType type, Vec3 delta, Operation<Void> original) {
        Vec3 previous = entity.position();
        original.call(entity, type, delta);
        if (InsidePathEntity.on()) {
            ((InsidePathEntity) entity).vbp$applyEffectsFromBlocks(previous, entity.position());
            ((InsidePathEntity) entity).vbp$removeLatestMovementRecording();
        }
    }
}
