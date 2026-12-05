package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.worldgen.LakeShell;
import com.coolfreeze23.vbparity.ldata.worldgen.NativeFeatureFields;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-F05: native lakes test their configuration's predicates where 1.21.1 hard-codes tags (see {@link LakeShell}):
 * {@code can_place_feature} on every shell cell, {@code can_replace_with_air_or_fluid} for the fill and the ice,
 * {@code can_replace_with_barrier} for the barrier. Only lakes whose configuration has native fields change.
 * {@code getBlockState} ordinals of 1.21.1 {@code place}: 0 and 1 shell, 2 fill, 3 barrier, 4 ice.
 */
@Mixin(LakeFeature.class)
public abstract class LakePredicatesMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/feature/stateproviders/BlockStateProvider;getState(Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
        ordinal = 0))
    private BlockState vbp$fluid(BlockStateProvider provider, RandomSource random, BlockPos pos, Operation<BlockState> original) {
        BlockState fluid = original.call(provider, random, pos);
        LakeShell.FLUID.set(fluid);
        return fluid;
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/WorldGenLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", ordinal = 0))
    private BlockState vbp$shellFirst(WorldGenLevel level, BlockPos pos, Operation<BlockState> original,
                                      @Local(argsOnly = true) FeaturePlaceContext<LakeFeature.Configuration> context) {
        return LakeShell.shell(context.config(), level, pos, original.call(level, pos));
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/WorldGenLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", ordinal = 1))
    private BlockState vbp$shellSecond(WorldGenLevel level, BlockPos pos, Operation<BlockState> original,
                                       @Local(argsOnly = true) FeaturePlaceContext<LakeFeature.Configuration> context) {
        return LakeShell.shell(context.config(), level, pos, original.call(level, pos));
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/WorldGenLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", ordinal = 2))
    private BlockState vbp$fillRead(WorldGenLevel level, BlockPos pos, Operation<BlockState> original) {
        LakeShell.POS.set(pos);
        return original.call(level, pos);
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/WorldGenLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", ordinal = 3))
    private BlockState vbp$barrierRead(WorldGenLevel level, BlockPos pos, Operation<BlockState> original) {
        LakeShell.POS.set(pos);
        return original.call(level, pos);
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/WorldGenLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", ordinal = 4))
    private BlockState vbp$iceRead(WorldGenLevel level, BlockPos pos, Operation<BlockState> original) {
        LakeShell.POS.set(pos);
        return original.call(level, pos);
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/feature/LakeFeature;canReplaceBlock(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean vbp$canReplaceWithAirOrFluid(LakeFeature feature, BlockState state, Operation<Boolean> original,
                                                @Local(argsOnly = true) FeaturePlaceContext<LakeFeature.Configuration> context) {
        NativeFeatureFields.LakeFields fields = NativeFeatureFields.of(context.config(), NativeFeatureFields.LakeFields.class);
        if (fields == null || fields.canReplaceWithAirOrFluid() == null) {
            return original.call(feature, state);
        }
        return fields.canReplaceWithAirOrFluid().test(context.level(), LakeShell.POS.get());
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$barrierCannotReplace(BlockState state, TagKey<Block> tag, Operation<Boolean> original,
                                             @Local(argsOnly = true) FeaturePlaceContext<LakeFeature.Configuration> context) {
        NativeFeatureFields.LakeFields fields = NativeFeatureFields.of(context.config(), NativeFeatureFields.LakeFields.class);
        if (fields == null || fields.canReplaceWithBarrier() == null) {
            return original.call(state, tag);
        }
        // 1.21.1: blockstate.isSolid() && !blockstate.is(LAVA_POOL_STONE_CANNOT_REPLACE); native: && canReplaceWithBarrier.test
        return !fields.canReplaceWithBarrier().test(context.level(), LakeShell.POS.get());
    }
}
