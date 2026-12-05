package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.worldgen.NativeFeatureFields;
import com.coolfreeze23.vbparity.ldata.worldgen.WorldgenPredicates;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Column;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.LargeDripstoneFeature;
import net.minecraft.world.level.levelgen.feature.configurations.LargeDripstoneConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-F05: native large dripstone scans for a floor and ceiling of {@code isBaseOrLava(state, dripstone_block,
 * replaceable_blocks)}; 1.21.1 hard-codes {@code #dripstone_replaceable_blocks}. With a native {@code replaceable_blocks}
 * the scan's second predicate is native's.
 */
@Mixin(LargeDripstoneFeature.class)
public abstract class LargeDripstoneReplaceableMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/Column;scan(Lnet/minecraft/world/level/LevelSimulatedReader;Lnet/minecraft/core/BlockPos;ILjava/util/function/Predicate;Ljava/util/function/Predicate;)Ljava/util/Optional;"))
    private Optional<Column> vbp$replaceableBlocks(LevelSimulatedReader level, BlockPos pos, int range, Predicate<BlockState> empty,
                                                   Predicate<BlockState> base, Operation<Optional<Column>> original,
                                                   @Local(argsOnly = true) FeaturePlaceContext<LargeDripstoneConfiguration> context) {
        NativeFeatureFields.DripstoneFields fields = NativeFeatureFields.of(context.config(), NativeFeatureFields.DripstoneFields.class);
        return original.call(level, pos, range, empty, fields == null ? base : WorldgenPredicates.dripstoneBaseOrLava(fields.replaceableBlocks()));
    }
}
