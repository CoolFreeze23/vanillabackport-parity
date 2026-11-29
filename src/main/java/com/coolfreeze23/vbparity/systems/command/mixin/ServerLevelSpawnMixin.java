package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.systems.command.WorldSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-25: any other change of the overworld spawn (world creation, mods, the 1.21.1 command) replaces the whole
 * respawn data, as native. Re-setting the same position and angle (a ticket refresh) changes nothing.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelSpawnMixin {
    @Unique
    private BlockPos vbp$oldSpawnPos;
    @Unique
    private float vbp$oldSpawnAngle;

    @Inject(method = "setDefaultSpawnPos", at = @At("HEAD"))
    private void vbp$rememberSpawn(BlockPos pos, float angle, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        vbp$oldSpawnPos = self.getSharedSpawnPos();
        vbp$oldSpawnAngle = self.getSharedSpawnAngle();
    }

    @Inject(method = "setDefaultSpawnPos", at = @At("TAIL"))
    private void vbp$resetRespawnData(BlockPos pos, float angle, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (!self.dimension().equals(Level.OVERWORLD) || (pos.equals(vbp$oldSpawnPos) && angle == vbp$oldSpawnAngle)) {
            return;
        }
        try {
            WorldSpawn.onVanillaSetSpawn(self);
        } catch (RuntimeException ignored) {
            // Level data not ready yet (world creation); nothing stored to reset.
        }
    }
}
