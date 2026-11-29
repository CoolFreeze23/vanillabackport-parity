package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.enums.BubbleColumnDirection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VBLK-D02: native bubble columns read #enables_bubble_column_push_up / #enables_bubble_column_drag_down for the block
 * below and the fluid tag #bubble_column_can_occupy (source liquid blocks) for the space. NeoForge's
 * getBubbleColumnDirection stays first, so modded column sources keep working; the tags only add.
 */
@Mixin(BubbleColumnBlock.class)
public abstract class BubbleColumnTagMixin {
    @Unique
    private static BubbleColumnDirection vbp$withTags(BlockState state, BubbleColumnDirection direction) {
        if (direction == BubbleColumnDirection.NONE) {
            if (state.is(NativeBlockTags.ENABLES_BUBBLE_COLUMN_PUSH_UP)) {
                return BubbleColumnDirection.UPWARD;
            }
            if (state.is(NativeBlockTags.ENABLES_BUBBLE_COLUMN_DRAG_DOWN)) {
                return BubbleColumnDirection.DOWNWARD;
            }
        }
        return direction;
    }

    @WrapOperation(method = "getColumnState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getBubbleColumnDirection()Lnet/neoforged/neoforge/common/enums/BubbleColumnDirection;"))
    private static BubbleColumnDirection vbp$columnDirection(BlockState state, Operation<BubbleColumnDirection> original) {
        return vbp$withTags(state, original.call(state));
    }

    @WrapOperation(method = "canSurvive", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getBubbleColumnDirection()Lnet/neoforged/neoforge/common/enums/BubbleColumnDirection;"))
    private BubbleColumnDirection vbp$surviveDirection(BlockState state, Operation<BubbleColumnDirection> original) {
        return vbp$withTags(state, original.call(state));
    }

    @ModifyReturnValue(method = "canExistIn", at = @At("RETURN"))
    private static boolean vbp$occupyTag(boolean canExist, @Local(argsOnly = true) BlockState state) {
        if (canExist) {
            return true;
        }
        FluidState fluid = state.getFluidState();
        return fluid.is(NativeBlockTags.BUBBLE_COLUMN_CAN_OCCUPY) && state.getBlock() instanceof LiquidBlock && fluid.isSource() && fluid.getAmount() >= 8;
    }
}
