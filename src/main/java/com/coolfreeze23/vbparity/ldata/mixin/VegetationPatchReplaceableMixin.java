package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.worldgen.NativeFeatureFields;
import com.coolfreeze23.vbparity.ldata.worldgen.WorldgenPredicates;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.VegetationPatchFeature;
import net.minecraft.world.level.levelgen.feature.configurations.VegetationPatchConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DATA-F05: a vegetation patch whose native {@code replaceable} is written inline replaces the listed blocks. */
@Mixin(VegetationPatchFeature.class)
public abstract class VegetationPatchReplaceableMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/feature/VegetationPatchFeature;placeGroundPatch(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/levelgen/feature/configurations/VegetationPatchConfiguration;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Ljava/util/function/Predicate;II)Ljava/util/Set;"))
    private Set<BlockPos> vbp$replaceable(VegetationPatchFeature feature, WorldGenLevel level, VegetationPatchConfiguration config, RandomSource random,
                                          BlockPos origin, Predicate<BlockState> replaceable, int xRadius, int zRadius, Operation<Set<BlockPos>> original) {
        NativeFeatureFields.VegetationFields fields = NativeFeatureFields.of(config, NativeFeatureFields.VegetationFields.class);
        return original.call(feature, level, config, random, origin, fields == null ? replaceable : WorldgenPredicates.in(fields.replaceable()),
            xRadius, zRadius);
    }
}
