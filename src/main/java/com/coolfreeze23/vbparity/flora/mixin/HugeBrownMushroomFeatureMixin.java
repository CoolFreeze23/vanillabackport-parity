package com.coolfreeze23.vbparity.flora.mixin;

import com.coolfreeze23.vbparity.flora.NativeHugeMushrooms;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.HugeBrownMushroomFeature;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** TBLK-203: the cap placement test (see NativeHugeMushrooms). */
@Mixin(HugeBrownMushroomFeature.class)
public abstract class HugeBrownMushroomFeatureMixin {
    @WrapOperation(
        method = "makeCap",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z")
    )
    private boolean vbp$nativeCapReplace(
        BlockState state, BlockGetter level, BlockPos pos, Operation<Boolean> original,
        @Local(argsOnly = true) RandomSource random, @Local(argsOnly = true) BlockPos origin, @Local(argsOnly = true) HugeMushroomFeatureConfiguration config
    ) {
        if (!NativeHugeMushrooms.enabled()) {
            return original.call(state, level, pos);
        }
        return NativeHugeMushrooms.blocked(state, config.capProvider, random, origin);
    }
}
