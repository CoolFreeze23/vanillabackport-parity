package com.coolfreeze23.vbparity.flora.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.MatchingBlockTagPredicate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** TBLK-202: worldgen predicates that match #replaceable_by_trees (the rooted azalea tree) see the native tag content too. */
@Mixin(MatchingBlockTagPredicate.class)
public abstract class MatchingBlockTagPredicateMixin {
    @Shadow
    @Final
    TagKey<Block> tag;

    @ModifyReturnValue(method = "test(Lnet/minecraft/world/level/block/state/BlockState;)Z", at = @At("RETURN"))
    private boolean vbp$replaceableByTrees(boolean matches, BlockState state) {
        return matches
            || this.tag == BlockTags.REPLACEABLE_BY_TREES && ParityConfig.NATIVE_TREES_REPLACE_FLOWERS.get() && state.is(BlockTags.SMALL_FLOWERS);
    }
}
