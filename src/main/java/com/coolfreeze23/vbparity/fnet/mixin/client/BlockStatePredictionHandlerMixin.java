package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.client.PredictionTeleport;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-CLIENTUI-01: native lastTeleportSequence in {@code endPredictionsUpTo}. */
@Mixin(BlockStatePredictionHandler.class)
public abstract class BlockStatePredictionHandlerMixin implements PredictionTeleport.Handler {
    @Shadow
    private int currentSequenceNr;

    @Unique
    private int vbp$lastTeleportSequence = -1;
    @Unique
    private int vbp$endingSequence;

    @Override
    public void vbp$onTeleport() {
        this.vbp$lastTeleportSequence = this.currentSequenceNr;
    }

    @Inject(method = "endPredictionsUpTo", at = @At("HEAD"))
    private void vbp$endingSequence(int sequence, ClientLevel level, CallbackInfo ci) {
        this.vbp$endingSequence = sequence;
    }

    /** Native: {@code syncBlockState(pos, state, lastTeleportSequence < sequence ? playerPos : null)}. */
    @WrapOperation(method = "endPredictionsUpTo", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;syncBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/phys/Vec3;)V"))
    private void vbp$noSnapBackAfterTeleport(ClientLevel level, BlockPos pos, BlockState state, Vec3 playerPos, Operation<Void> original) {
        if (PredictionTeleport.on() && this.vbp$lastTeleportSequence >= this.vbp$endingSequence) {
            // native ClientLevel.syncBlockState with a null player position: only the block is put back
            if (level.getBlockState(pos) != state) {
                level.setBlock(pos, state, 19);
            }
            return;
        }
        original.call(level, pos, state, playerPos);
    }
}
