package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.worldgen.NativeFeatureFields;
import com.coolfreeze23.vbparity.ldata.worldgen.WorldgenPredicates;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.RootSystemFeature;
import net.minecraft.world.level.levelgen.feature.configurations.RootSystemConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-F05: native root systems. {@code spaceForTree} ends with the level test of {@code level_test_distance} /
 * {@code max_level_deviation}; {@code placeDirtAndTree} stops climbing once above the world surface; an inline
 * {@code root_replaceable} list is honoured.
 */
@Mixin(RootSystemFeature.class)
public abstract class RootSystemNativeMixin {
    @Inject(method = "spaceForTree", at = @At("RETURN"), cancellable = true)
    private static void vbp$levelTest(WorldGenLevel level, RootSystemConfiguration config, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            NativeFeatureFields.RootFields fields = NativeFeatureFields.of(config, NativeFeatureFields.RootFields.class);
            if (fields != null && !WorldgenPredicates.rootLevelTest(level, pos, fields.levelTestDistance(), fields.maxLevelDeviation())) {
                cir.setReturnValue(false);
            }
        }
    }

    @WrapOperation(method = "placeDirtAndTree", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/blockpredicates/BlockPredicate;test(Ljava/lang/Object;Ljava/lang/Object;)Z"))
    private static boolean vbp$stopAboveSurface(BlockPredicate predicate, Object level, Object pos, Operation<Boolean> original) {
        if (NativeFeatureFields.enabled() && WorldgenPredicates.aboveWorldSurface((WorldGenLevel) level, (BlockPos) pos)) {
            return false;
        }
        return original.call(predicate, level, pos);
    }

    @WrapOperation(method = "placeRootedDirt", at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"))
    private static boolean vbp$rootReplaceable(Predicate<BlockState> predicate, Object state, Operation<Boolean> original,
                                               @Local(argsOnly = true) RootSystemConfiguration config) {
        NativeFeatureFields.RootFields fields = NativeFeatureFields.of(config, NativeFeatureFields.RootFields.class);
        if (fields == null || fields.rootReplaceable() == null) {
            return original.call(predicate, state);
        }
        return fields.rootReplaceable().test((BlockState) state);
    }
}
