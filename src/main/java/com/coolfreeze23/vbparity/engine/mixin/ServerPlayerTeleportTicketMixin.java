package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-A04 (part 3): the current game has no post-teleport ticket; a teleported player's chunks come from its own player
 * tickets only, so a ticketless spectator's /tp destination is not block-ticked for 5 ticks. Gated by
 * native_dimension_activity.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerTeleportTicketMixin {
    @WrapWithCondition(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerChunkCache;addRegionTicket(Lnet/minecraft/server/level/TicketType;Lnet/minecraft/world/level/ChunkPos;ILjava/lang/Object;)V"))
    private <T> boolean vbp$noPostTeleportTicket(ServerChunkCache cache, TicketType<T> type, ChunkPos pos, int distance, T value) {
        return type != TicketType.POST_TELEPORT || !ParityConfig.on(ParityConfig.NATIVE_DIMENSION_ACTIVITY);
    }
}
