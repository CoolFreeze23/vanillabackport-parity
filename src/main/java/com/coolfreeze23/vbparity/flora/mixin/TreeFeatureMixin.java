package com.coolfreeze23.vbparity.flora.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * TBLK-202 (vanilla half): native #minecraft:replaceable_by_trees includes #minecraft:small_flowers, so trunks and leaves
 * replace every small flower in their way. The add-on's tag file already adds the eyeblossoms; the rest of the vanilla
 * small flowers come in here, behind native_trees_replace_flowers (see also MatchingBlockTagPredicateMixin).
 */
@Mixin(TreeFeature.class)
public abstract class TreeFeatureMixin {
    @ModifyReturnValue(method = "validTreePos", at = @At("RETURN"))
    private static boolean vbp$replaceSmallFlowers(boolean valid, LevelSimulatedReader level, BlockPos pos) {
        return valid || ParityConfig.NATIVE_TREES_REPLACE_FLOWERS.get() && level.isStateAtPosition(pos, state -> state.is(BlockTags.SMALL_FLOWERS));
    }
}
