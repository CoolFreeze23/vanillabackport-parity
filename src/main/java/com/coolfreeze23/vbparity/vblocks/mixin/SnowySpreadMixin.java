package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-G04: native SpreadingSnowyBlock sets SNOWY from SnowyBlock.isSnowySetting: the block above is in #snow. */
@Mixin(SpreadingSnowyDirtBlock.class)
public abstract class SnowySpreadMixin {
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean vbp$snowTag(BlockState state, Block block, Operation<Boolean> original) {
        if (block == Blocks.SNOW && ParityConfig.NATIVE_SNOWY_SPREAD.get()) {
            return state.is(BlockTags.SNOW);
        }
        return original.call(state, block);
    }
}
