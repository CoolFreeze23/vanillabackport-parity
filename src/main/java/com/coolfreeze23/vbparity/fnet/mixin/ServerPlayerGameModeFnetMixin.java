package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.fnet.BuildMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-SERVER-32: native {@code handleBlockBreakAction}: starting to break a block under spawn protection shows the
 * spawn-protection message and acknowledges the action without a block update.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeFnetMixin {
    @Shadow
    protected ServerLevel level;
    @Shadow
    @Final
    protected ServerPlayer player;

    @Shadow
    private void debugLogging(BlockPos pos, boolean terminate, int sequence, String message) {
        throw new AssertionError();
    }

    @Inject(method = "handleBlockBreakAction", cancellable = true, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;mayInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)Z"))
    private void vbp$spawnProtectionMessage(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face, int maxBuildHeight, int sequence,
                                            CallbackInfo ci) {
        if (BuildMessages.on() && this.level.getServer().isUnderSpawnProtection(this.level, pos, this.player)) {
            BuildMessages.sendSpawnProtection(this.player, pos);
            this.debugLogging(pos, false, sequence, "spawn protection");
            ci.cancel();
        }
    }
}
