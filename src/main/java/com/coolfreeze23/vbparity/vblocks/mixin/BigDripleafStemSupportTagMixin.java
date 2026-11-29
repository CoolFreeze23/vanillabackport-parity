package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-D02: big dripleaf stems also stand on #supports_big_dripleaf. */
@Mixin(BigDripleafStemBlock.class)
public abstract class BigDripleafStemSupportTagMixin {
    @WrapOperation(method = {"canSurvive"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$nativeTag(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        return tag == BlockTags.BIG_DRIPLEAF_PLACEABLE ? original.call(state, tag) || state.is(NativeBlockTags.SUPPORTS_BIG_DRIPLEAF) : original.call(state, tag);
    }
}
