package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CommandBlock;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace A-NEW-11: native CommandBlock.setPlacedBy goes through setPoweredAndUpdate: when the power changes to on
 * and the block is neither automatic nor a chain block, the condition is met and a 1-tick run is scheduled.
 */
@Mixin(CommandBlock.class)
public abstract class CommandBlockPlacementMixin {
    @WrapOperation(method = "setPlacedBy", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/entity/CommandBlockEntity;setPowered(Z)V"))
    private void vbp$setPoweredAndUpdate(CommandBlockEntity blockEntity, boolean powered, Operation<Void> original,
                                         @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        if (!ParityConfig.NATIVE_COMMAND_BLOCK_PLACEMENT.get()) {
            original.call(blockEntity, powered);
            return;
        }
        boolean wasPowered = blockEntity.isPowered();
        if (powered != wasPowered) {
            original.call(blockEntity, powered);
            if (powered && !blockEntity.isAutomatic() && blockEntity.getMode() != CommandBlockEntity.Mode.SEQUENCE) {
                blockEntity.markConditionMet();
                level.scheduleTick(pos, (Block) (Object) this, 1);
            }
        }
    }
}
