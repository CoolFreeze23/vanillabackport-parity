package com.coolfreeze23.vbparity.copper.mixin;

import com.blackgear.vanillabackport.common.level.blocks.CopperGolemStatueBlock;
import com.coolfreeze23.vbparity.copper.StatueSignals;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CopperGolemStatueBlock.class)
public abstract class CopperGolemStatueBlockMixin {
    /** COPPER-12: native outputs pose ordinal + 1 (standing 1, sitting 2, running 3, star 4). */
    @ModifyReturnValue(method = "getAnalogOutputSignal", at = @At("RETURN"))
    private int vbparity$poseSignal(int signal) {
        return signal + 1;
    }

    /**
     * COPPER-12 / TBLK-152: native affectNeighborsAfterRemoval sends one comparator update when the statue's block goes away
     * (removed, or replaced by another statue block), and only when the setBlock flags include 1 or a piston moved it.
     */
    @Inject(method = "onRemove", at = @At("TAIL"))
    private void vbparity$updateComparators(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean movedByPiston, CallbackInfo ci) {
        if (!oldState.is(newState.getBlock()) && ((StatueSignals.currentFlags() & 1) != 0 || movedByPiston)) {
            level.updateNeighbourForOutputSignal(pos, oldState.getBlock());
        }
    }

    /**
     * TBLK-152: NeoForge's Level#removeBlockEntity also sends a comparator update, which made two per removal (and two even
     * for flag-2 removals). Native removes the block entity without one; the update above is the only one.
     */
    @WrapOperation(method = "onRemove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;removeBlockEntity(Lnet/minecraft/core/BlockPos;)V"))
    private void vbparity$silentBlockEntityRemoval(Level level, BlockPos pos, Operation<Void> original) {
        if (!level.isOutsideBuildHeight(pos)) {
            level.getChunkAt(pos).removeBlockEntity(pos);
        }
    }
}
