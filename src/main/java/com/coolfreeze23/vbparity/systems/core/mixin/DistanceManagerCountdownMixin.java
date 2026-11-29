package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.ChunkActivity;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.Ticket;
import net.minecraft.util.SortedArraySet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-03: natively a timed ticket (portal, ender pearl, post-teleport; not unknown) only counts down while its chunk has no
 * holder or the holder is ready for saving ({@code TicketStorage.canTicketExpire}).
 */
@Mixin(DistanceManager.class)
public abstract class DistanceManagerCountdownMixin {
    @Shadow
    @Final
    Long2ObjectOpenHashMap<SortedArraySet<Ticket<?>>> tickets;

    @Shadow
    protected abstract ChunkHolder getChunk(long chunkPos);

    @Inject(method = "purgeStaleTickets", at = @At("HEAD"))
    private void vbp$pauseWhileBusy(CallbackInfo ci) {
        if (!com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_PERSISTENT_PORTAL_TICKETS)) {
            return;
        }
        ChunkActivity.pauseCountdowns(this.tickets, chunk -> {
            ChunkHolder holder = this.getChunk(chunk);
            return holder != null && !holder.isReadyForSaving();
        });
    }
}
