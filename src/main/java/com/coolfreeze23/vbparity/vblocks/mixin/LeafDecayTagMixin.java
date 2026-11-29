package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-D02: leaves also stay (distance 0) next to #prevents_nearby_leaf_decay (1.21.1: #logs). */
@Mixin(LeavesBlock.class)
public abstract class LeafDecayTagMixin {
    @WrapOperation(method = "getOptionalDistanceAt", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean vbp$nativeTag(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        return tag == BlockTags.LOGS ? original.call(state, tag) || state.is(NativeBlockTags.PREVENTS_NEARBY_LEAF_DECAY) : original.call(state, tag);
    }
}
