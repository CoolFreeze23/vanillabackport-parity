package com.coolfreeze23.vbparity.vblocks.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.block.ComposterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * VBLK-X04 (client): native ComposterBlock.handleFill spreads the particles over 0.1875 + 0.625 * r (1.21.1: the
 * floats 0.13125F + 0.7375F, widened to double by javac).
 */
@Mixin(ComposterBlock.class)
public abstract class ComposterParticlesMixin {
    @ModifyConstant(method = "handleFill", constant = @Constant(doubleValue = (double) 0.13125F))
    private static double vbp$particleStart(double value) {
        return ParityConfig.NATIVE_BLOCK_DETAILS.get() ? 0.1875 : value;
    }

    @ModifyConstant(method = "handleFill", constant = @Constant(doubleValue = (double) 0.7375F))
    private static double vbp$particleSpan(double value) {
        return ParityConfig.NATIVE_BLOCK_DETAILS.get() ? 0.625 : value;
    }
}
