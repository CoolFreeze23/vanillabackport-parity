package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeWorldgenTypes;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Deque;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;

/**
 * DATA-F05: the level of the feature being placed, for the native {@code rule_based_state_provider}, whose 1.21.1
 * {@code getState(random, pos)} has no level argument (native passes it). Every configured feature, nested ones and
 * sapling growth included, goes through this method.
 */
@Mixin(Feature.class)
public abstract class FeaturePlaceLevelMixin {
    @WrapMethod(method = "place(Lnet/minecraft/world/level/levelgen/feature/configurations/FeatureConfiguration;Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z")
    private boolean vbp$trackLevel(FeatureConfiguration config, WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin,
                                   Operation<Boolean> original) {
        Deque<WorldGenLevel> stack = NativeWorldgenTypes.PLACING.get();
        stack.addLast(level);
        try {
            return original.call(config, level, generator, random, origin);
        } finally {
            stack.pollLast();
        }
    }
}
