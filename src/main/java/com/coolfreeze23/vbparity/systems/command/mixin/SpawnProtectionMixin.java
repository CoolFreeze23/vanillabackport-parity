package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.WorldSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-25: native spawn protection is around the world respawn data, in its dimension (1.21.1: overworld only). */
@Mixin(DedicatedServer.class)
public abstract class SpawnProtectionMixin {
    @Inject(method = "isUnderSpawnProtection", at = @At("HEAD"), cancellable = true)
    private void vbp$respawnDataProtection(ServerLevel level, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir) {
        DedicatedServer self = (DedicatedServer) (Object) this;
        if (!ParityConfig.NATIVE_SPAWN_ROTATION.get() || !WorldSpawn.isCustom(self)) {
            return;
        }
        cir.setReturnValue(WorldSpawn.isUnderSpawnProtection(WorldSpawn.get(self), level, pos,
            self.getPlayerList().getOps().isEmpty(), self.getPlayerList().isOp(player.getGameProfile()), self.getSpawnProtectionRadius()));
    }
}
