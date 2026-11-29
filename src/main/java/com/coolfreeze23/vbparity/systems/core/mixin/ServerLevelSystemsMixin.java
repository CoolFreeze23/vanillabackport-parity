package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.ChunkActivity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-01: no spawn chunks. SYS-02: a dimension stays active while it has a keep-active ticket, and its empty timer only
 * runs while the game runs normally. SYS-15: no entity discard from spawn-animals / spawn-npcs.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelSystemsMixin {
    @ModifyExpressionValue(method = "setDefaultSpawnPos", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/GameRules;getInt(Lnet/minecraft/world/level/GameRules$Key;)I"))
    private int vbp$noSpawnChunks(int radius) {
        return com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_NO_SPAWN_CHUNKS) ? 0 : radius;
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/common/world/chunk/ForcedChunkManager;hasForcedChunks(Lnet/minecraft/server/level/ServerLevel;)Z"))
    private boolean vbp$keepActiveTickets(boolean forced) {
        return forced || com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_DIMENSION_ACTIVITY) && ChunkActivity.hasActiveTickets((ServerLevel) (Object) this);
    }

    @WrapOperation(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerLevel;emptyTime:I", opcode = Opcodes.PUTFIELD))
    private void vbp$emptyTimeOnlyWhileRunning(ServerLevel level, int value, Operation<Void> original) {
        if (com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_DIMENSION_ACTIVITY) && !level.tickRateManager().runsNormally()) {
            original.call(level, value - 1);
        } else {
            original.call(level, value);
        }
    }

    /**
     * Native compares the timer after the increment ({@code emptyTime++; if (emptyTime < 300)}); 1.21.1 compares the value
     * before it ({@code emptyTime++ < 300}). While running, "old + 1 < 300" is "old < 299".
     */
    @ModifyConstant(method = "tick", constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 300))
    private int vbp$nativeEmptyThreshold(int threshold) {
        return com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_DIMENSION_ACTIVITY) && ((ServerLevel) (Object) this).tickRateManager().runsNormally() ? threshold - 1 : threshold;
    }

    @Inject(method = "shouldDiscardEntity", at = @At("HEAD"), cancellable = true)
    private void vbp$noPropertyDiscard(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_SERVER_PROPERTIES)) {
            cir.setReturnValue(false);
        }
    }
}
