package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-UI12, spreading: the current game only rolls nextInt(10) for seagrass that is a valid bone meal target (water
 * above), so the random sequence of underwater bone meal follows native.
 */
@Mixin(BoneMealItem.class)
public abstract class BoneMealSeagrassMixin {
    @WrapOperation(method = "growWaterPlant", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private static boolean vbp$seagrassNeedsWater(BlockState state, Block block, Operation<Boolean> original,
                                                  @Local(argsOnly = true) Level level, @Local(ordinal = 1) BlockPos testPos) {
        boolean is = original.call(state, block);
        if (is && block == Blocks.SEAGRASS && ParityConfig.NATIVE_SEAGRASS_BONEMEAL.get()) {
            return level.getBlockState(testPos.above()).is(Blocks.WATER);
        }
        return is;
    }
}
