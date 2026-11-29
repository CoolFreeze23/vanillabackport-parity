package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.VBlocks;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-F01: native tickChunk has no thunder section (it moved to tickThunder, run for spawning chunks only). */
@Mixin(ServerLevel.class)
public abstract class TickChunkThunderMixin {
    @ModifyExpressionValue(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;isThundering()Z"))
    private boolean vbp$noThunderInRandomTickPass(boolean thundering) {
        return thundering && !VBlocks.RANDOM_TICK_PASS.get();
    }
}
