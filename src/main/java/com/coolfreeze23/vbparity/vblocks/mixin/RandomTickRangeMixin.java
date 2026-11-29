package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteMaps;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-F01: native ServerChunkCache.tickChunks. Spawning chunks (player-close, plus NeoForge force-ticking chunks as in
 * 1.21.1) keep their inhabited time and natural spawning, and get thunder (native tickSpawningChunk: before spawning,
 * only when entity-ticking). The random-tick / ice-and-snow pass then runs over every entity-ticking chunk in
 * ticket-map order (native ChunkMap.forEachBlockTickingChunk -> DistanceManager.forEachEntityTickingChunk), before
 * the custom spawners. tickChunk(chunk, 0) runs only its thunder section; the random-tick pass runs tickChunk with
 * its thunder section skipped (TickChunkThunderMixin).
 */
@Mixin(ServerChunkCache.class)
public abstract class RandomTickRangeMixin {
    @Shadow
    @Final
    public ServerLevel level;

    @Shadow
    @Final
    private DistanceManager distanceManager;

    @Shadow
    @Nullable
    private ChunkHolder getVisibleChunkIfPresent(long chunkPos) {
        throw new AssertionError();
    }

    @WrapOperation(method = "tickChunks", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/chunk/LevelChunk;incrementInhabitedTime(J)V"))
    private void vbp$thunderBeforeSpawning(LevelChunk chunk, long amount, Operation<Void> original) {
        original.call(chunk, amount);
        if (ParityConfig.NATIVE_RANDOM_TICK_RANGE.get() && this.distanceManager.inEntityTickingRange(chunk.getPos().toLong())) {
            this.level.tickChunk(chunk, 0);
        }
    }

    @WrapOperation(method = "tickChunks", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;tickChunk(Lnet/minecraft/world/level/chunk/LevelChunk;I)V"))
    private void vbp$noPlayerRangeTick(ServerLevel level, LevelChunk chunk, int randomTickSpeed, Operation<Void> original) {
        if (!ParityConfig.NATIVE_RANDOM_TICK_RANGE.get()) {
            original.call(level, chunk, randomTickSpeed);
        }
    }

    @Inject(method = "tickChunks", at = @At(value = "INVOKE_STRING",
        target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=customSpawners"))
    private void vbp$tickEveryEntityTickingChunk(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_RANDOM_TICK_RANGE.get()) {
            return;
        }
        int tickSpeed = this.level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
        Long2ByteMap levels = ((TickingTrackerAccessor) (Object) ((DistanceManagerAccessor) (Object) this.distanceManager).vbp$tickingTicketsTracker()).vbp$chunks();
        // Collect first: a random tick can add or remove tickets.
        LongArrayList keys = new LongArrayList();
        for (Long2ByteMap.Entry entry : Long2ByteMaps.fastIterable(levels)) {
            if (ChunkLevel.isEntityTicking(entry.getByteValue())) {
                keys.add(entry.getLongKey());
            }
        }
        VBlocks.RANDOM_TICK_PASS.set(true);
        try {
            for (int i = 0; i < keys.size(); i++) {
                ChunkHolder holder = this.getVisibleChunkIfPresent(keys.getLong(i));
                if (holder != null) {
                    LevelChunk chunk = holder.getTickingChunk();
                    if (chunk != null) {
                        this.level.tickChunk(chunk, tickSpeed);
                    }
                }
            }
        } finally {
            VBlocks.RANDOM_TICK_PASS.set(false);
        }
    }
}
