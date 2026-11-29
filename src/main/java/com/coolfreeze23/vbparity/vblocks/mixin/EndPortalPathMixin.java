package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.VBlocks;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.EndPortalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VBLK-X01: native EndPortalBlock enters the entity when its swept box crossed the portal shape
 * (getEntityInsideCollisionShape); 1.21.1 tests the final box only. During a path visit that already checked the
 * shape, the 1.21.1 final-box test is skipped.
 */
@Mixin(EndPortalBlock.class)
public abstract class EndPortalPathMixin {
    @ModifyExpressionValue(method = "entityInside", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/shapes/Shapes;joinIsNotEmpty(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Z"))
    private boolean vbp$sweptShape(boolean overlaps) {
        return overlaps || VBlocks.PATH_VISIT.get();
    }
}
