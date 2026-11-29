package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.FrostedIceBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace D-NEW-5: native FrostedIceBlock.tick reads only block light in the End. With VanillaBackport's End sky
 * light (end flashes) the 1.21.1 max local raw brightness reads 15 and frost-walker ice melts at once.
 */
@Mixin(FrostedIceBlock.class)
public abstract class FrostedIceEndMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;getMaxLocalRawBrightness(Lnet/minecraft/core/BlockPos;)I"))
    private int vbp$endBlockLight(ServerLevel level, BlockPos pos, Operation<Integer> original) {
        if (level.dimension() == Level.END && ParityConfig.NATIVE_FROSTED_ICE_END.get()) {
            return level.getBrightness(LightLayer.BLOCK, pos);
        }
        return original.call(level, pos);
    }
}
