package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-BLOCKS-06 (VBLK-D02 call site). Tall seagrass also cannot stand on #cannot_support_seagrass, like seagrass. */
@Mixin(TallSeagrassBlock.class)
public abstract class TallSeagrassSupportTagMixin {
    @WrapOperation(method = "mayPlaceOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean vbp$nativeTag(BlockState state, Block block, Operation<Boolean> original) {
        return block == Blocks.MAGMA_BLOCK ? original.call(state, block) || state.is(NativeBlockTags.CANNOT_SUPPORT_SEAGRASS) : original.call(state, block);
    }
}
