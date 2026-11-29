package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** VP-UI12: seagrass is a bone meal target only with water above it, as in the current game (1.21.1: always). */
@Mixin(SeagrassBlock.class)
public abstract class SeagrassBonemealMixin {
    @Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
    private void vbp$waterAbove(LevelReader level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_SEAGRASS_BONEMEAL.get()) {
            cir.setReturnValue(level.getBlockState(pos.above()).is(Blocks.WATER));
        }
    }
}
