package com.coolfreeze23.vbparity.fblocks.mixin;

import com.coolfreeze23.vbparity.fblocks.FBlocks;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-BLOCKS-08: native candle flame and smoke offsets are exact 1/16 steps (1.21.1 rounds to 0.44 / 0.313 / 0.56). */
@Mixin(CandleBlock.class)
public abstract class CandleParticleOffsetsMixin {
    @Inject(method = "getParticleOffsets", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeOffsets(BlockState state, CallbackInfoReturnable<Iterable<Vec3>> cir) {
        if (FBlocks.on(ParityConfig.NATIVE_BLOCK_DETAILS)) {
            cir.setReturnValue(FBlocks.candleOffsets(state.getValue(CandleBlock.CANDLES)));
        }
    }
}
