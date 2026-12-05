package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.worldgen.NativeFeatureFields;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-F05: native {@code isValidPosition} tests the block below with the configuration's {@code can_place_on}
 * predicate; 1.21.1 hard-codes {@code isDirt || #mushroom_grow_block}. With a native {@code can_place_on}, the dirt test
 * answers the predicate and the tag test answers false, so {@code !isDirt && !is(tag)} is native's {@code !test}.
 */
@Mixin(AbstractHugeMushroomFeature.class)
public abstract class HugeMushroomCanPlaceOnMixin {
    @WrapOperation(method = "isValidPosition", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/feature/AbstractHugeMushroomFeature;isDirt(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean vbp$canPlaceOn(BlockState below, Operation<Boolean> original, @Local(argsOnly = true) LevelAccessor level,
                                   @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) HugeMushroomFeatureConfiguration config) {
        NativeFeatureFields.MushroomFields fields = NativeFeatureFields.of(config, NativeFeatureFields.MushroomFields.class);
        if (fields == null) {
            return original.call(below);
        }
        return NativeFeatureFields.test(fields.canPlaceOn(), level, pos.below());
    }

    @WrapOperation(method = "isValidPosition", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z", ordinal = 0))
    private boolean vbp$noGrowBlockFallback(BlockState below, TagKey<Block> tag, Operation<Boolean> original,
                                            @Local(argsOnly = true) HugeMushroomFeatureConfiguration config) {
        if (NativeFeatureFields.of(config, NativeFeatureFields.MushroomFields.class) != null) {
            return false;
        }
        return original.call(below, tag);
    }
}
