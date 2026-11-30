package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-F01: foliage is never placed over a block with {@code persistent=true} (player-placed leaves), as native
 * {@code tryPlaceLeaf}; the call returns false like a blocked position. No draw is taken on that path in either game.
 * Also covers VanillaBackport's poplar foliage, which calls the same helper.
 */
@Mixin(FoliagePlacer.class)
public abstract class FoliagePersistentLeavesMixin {
    @Inject(method = "tryPlaceLeaf", at = @At("HEAD"), cancellable = true)
    private static void vbp$keepPersistent(LevelSimulatedReader level, FoliagePlacer.FoliageSetter setter, RandomSource random,
                                           TreeConfiguration config, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.on(ParityConfig.NATIVE_KEEP_PERSISTENT_LEAVES)
            && level.isStateAtPosition(pos, s -> s.hasProperty(BlockStateProperties.PERSISTENT) && s.getValue(BlockStateProperties.PERSISTENT))) {
            cir.setReturnValue(false);
        }
    }
}
