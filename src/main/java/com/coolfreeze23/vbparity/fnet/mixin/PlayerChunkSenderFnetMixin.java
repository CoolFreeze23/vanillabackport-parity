package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.network.PlayerChunkSender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-SERVER-25: native clamps the unacknowledged-batch counter at 0 when a client acknowledges more batches than it got. */
@Mixin(PlayerChunkSender.class)
public abstract class PlayerChunkSenderFnetMixin {
    @Shadow
    private int unacknowledgedBatches;

    @Inject(method = "onChunkBatchReceivedByClient", at = @At(value = "FIELD",
        target = "Lnet/minecraft/server/network/PlayerChunkSender;unacknowledgedBatches:I", opcode = org.objectweb.asm.Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void vbp$clampBatches(float desiredBatchSize, CallbackInfo ci) {
        if (this.unacknowledgedBatches < 0 && ParityConfig.on(ParityConfig.NATIVE_CHUNK_BATCH_CLAMP)) {
            this.unacknowledgedBatches = 0;
        }
    }
}
