package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-A08: native ChunkMap.tick sends an entity's changes when its section changed, when it is entity-ticking, or when it
 * has {@code needsSync} (1.21.1 {@code hasImpulse}, cleared by ServerEntity.sendChanges).
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapImpulseSyncMixin {
    @ModifyExpressionValue(method = "tick()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ChunkMap$DistanceManager;inEntityTickingRange(J)Z"))
    private boolean vbp$syncImpulse(boolean ticking, @Local ChunkMap.TrackedEntity tracked) {
        return ticking || tracked.entity.hasImpulse && ParityConfig.on(ParityConfig.NATIVE_IMPULSE_SYNC);
    }
}
