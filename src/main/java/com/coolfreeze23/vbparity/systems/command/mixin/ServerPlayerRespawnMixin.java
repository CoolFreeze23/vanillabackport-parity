package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.RespawnPitch;
import com.coolfreeze23.vbparity.systems.command.WorldSpawn;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-25: a player's spawn point keeps a pitch (applied at a forced spawn point, as native), and respawning without a
 * spawn point goes to the world respawn data (any dimension, yaw and pitch) instead of the overworld spawn.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRespawnMixin implements RespawnPitch.Holder {
    @Unique
    private float vbp$respawnPitch;

    @Override
    public float vbp$respawnPitch() {
        return vbp$respawnPitch;
    }

    @Override
    public void vbp$setRespawnPitch(float pitch) {
        vbp$respawnPitch = pitch;
    }

    @Inject(method = "setRespawnPosition", at = @At("TAIL"))
    private void vbp$storePitch(ResourceKey<Level> dimension, BlockPos position, float angle, boolean forced, boolean sendMessage, CallbackInfo ci) {
        vbp$respawnPitch = position != null ? RespawnPitch.takePending() : 0.0F;
    }

    @Inject(method = "copyRespawnPosition", at = @At("HEAD"))
    private void vbp$copyPitchStart(ServerPlayer player, CallbackInfo ci) {
        RespawnPitch.setPending(((RespawnPitch.Holder) player).vbp$respawnPitch());
    }

    @Inject(method = "copyRespawnPosition", at = @At("TAIL"))
    private void vbp$copyPitchEnd(ServerPlayer player, CallbackInfo ci) {
        RespawnPitch.clearPending();
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readPitch(CompoundTag compound, CallbackInfo ci) {
        vbp$respawnPitch = compound.contains("SpawnX", 99) ? compound.getFloat("SpawnPitch") : 0.0F;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$savePitch(CompoundTag compound, CallbackInfo ci) {
        if (((ServerPlayer) (Object) this).getRespawnPosition() != null && vbp$respawnPitch != 0.0F) {
            compound.putFloat("SpawnPitch", vbp$respawnPitch);
        }
    }

    /** Respawn point found: native pitch is the stored one only for a forced point (not a bed or anchor). */
    @WrapOperation(method = "findRespawnPositionAndUseSpawnBlock", at = @At(value = "NEW",
        target = "(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;FFLnet/minecraft/world/level/portal/DimensionTransition$PostDimensionTransition;)Lnet/minecraft/world/level/portal/DimensionTransition;"))
    private DimensionTransition vbp$respawnPitch(ServerLevel level, Vec3 pos, Vec3 speed, float yRot, float xRot,
                                                 DimensionTransition.PostDimensionTransition post, Operation<DimensionTransition> original) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        float pitch = xRot;
        BlockPos spawn = self.getRespawnPosition();
        if (ParityConfig.NATIVE_SPAWN_ROTATION.get() && spawn != null && self.isRespawnForced()) {
            Block block = level.getBlockState(spawn).getBlock();
            boolean anchor = block instanceof RespawnAnchorBlock && RespawnAnchorBlock.canSetSpawn(level);
            boolean bed = block instanceof BedBlock && BedBlock.canSetSpawn(level);
            if (!anchor && !bed) {
                pitch = vbp$respawnPitch;
            }
        }
        return original.call(level, pos, speed, yRot, pitch, post);
    }

    /** No spawn point: native {@code TeleportTransition.createDefault} uses the world respawn data. */
    @WrapOperation(method = "findRespawnPositionAndUseSpawnBlock", at = @At(value = "NEW",
        target = "(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/portal/DimensionTransition$PostDimensionTransition;)Lnet/minecraft/world/level/portal/DimensionTransition;"))
    private DimensionTransition vbp$defaultRespawn(ServerLevel level, Entity entity, DimensionTransition.PostDimensionTransition post,
                                                   Operation<DimensionTransition> original) {
        DimensionTransition custom = vbp$worldSpawn(entity, post, false);
        return custom != null ? custom : original.call(level, entity, post);
    }

    /** Spawn point lost: native {@code TeleportTransition.missingRespawnBlock} uses the world respawn data. */
    @WrapOperation(method = "findRespawnPositionAndUseSpawnBlock", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/portal/DimensionTransition;missingRespawnBlock(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/portal/DimensionTransition$PostDimensionTransition;)Lnet/minecraft/world/level/portal/DimensionTransition;"))
    private DimensionTransition vbp$missingRespawn(ServerLevel level, Entity entity, DimensionTransition.PostDimensionTransition post,
                                                   Operation<DimensionTransition> original) {
        DimensionTransition custom = vbp$worldSpawn(entity, post, true);
        return custom != null ? custom : original.call(level, entity, post);
    }

    @Unique
    private DimensionTransition vbp$worldSpawn(Entity entity, DimensionTransition.PostDimensionTransition post, boolean missing) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (!ParityConfig.NATIVE_SPAWN_ROTATION.get() || !WorldSpawn.isCustom(self.server)) {
            return null;
        }
        WorldSpawn.RespawnData data = WorldSpawn.get(self.server);
        ServerLevel level = WorldSpawn.level(self.server);
        Vec3 pos = entity.adjustSpawnLocation(level, data.pos()).getBottomCenter();
        return new DimensionTransition(level, pos, Vec3.ZERO, data.yaw(), data.pitch(), missing, post);
    }
}
