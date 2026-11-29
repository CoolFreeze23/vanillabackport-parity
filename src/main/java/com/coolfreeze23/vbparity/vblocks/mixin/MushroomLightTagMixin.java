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

/** VBLK-D02: mushrooms also grow in any light on #overrides_mushroom_light_requirement. */
@Mixin(MushroomBlock.class)
public abstract class MushroomLightTagMixin {
    @WrapOperation(method = {"canSurvive"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$nativeTag(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        return tag == BlockTags.MUSHROOM_GROW_BLOCK ? original.call(state, tag) || state.is(NativeBlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT) : original.call(state, tag);
    }
}
