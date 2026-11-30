package com.coolfreeze23.vbparity.vui.mixin;

import com.coolfreeze23.vbparity.vui.LeavesCutout;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native LeavesBlock.skipRendering: without cutout leaves, faces between two leaf blocks are not drawn. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateLeavesMixin {
    @Shadow
    public abstract Block getBlock();

    @Inject(method = "skipRendering", at = @At("HEAD"), cancellable = true)
    private void vbp$fastLeaves(BlockState neighbor, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (!LeavesCutout.cutout && this.getBlock() instanceof LeavesBlock && neighbor.getBlock() instanceof LeavesBlock) {
            cir.setReturnValue(true);
        }
    }
}
