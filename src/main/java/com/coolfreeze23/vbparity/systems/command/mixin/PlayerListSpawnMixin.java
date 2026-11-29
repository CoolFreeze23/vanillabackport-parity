package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.WorldSpawn;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * SYS-25: a player joining for the first time is placed by the world respawn data, as native {@code PrepareSpawnTask}:
 * its dimension, the searched spawn position and its yaw and pitch (1.21.1 always uses the overworld and rotation 0, 0).
 */
@Mixin(PlayerList.class)
public abstract class PlayerListSpawnMixin {
    @Shadow
    @Final
    private MinecraftServer server;

    @Unique
    private static final ThreadLocal<Boolean> VBP_NEW_PLAYER = ThreadLocal.withInitial(() -> false);

    @WrapOperation(method = "placeNewPlayer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/players/PlayerList;load(Lnet/minecraft/server/level/ServerPlayer;)Ljava/util/Optional;"))
    private Optional<CompoundTag> vbp$noteNewPlayer(PlayerList list, ServerPlayer player, Operation<Optional<CompoundTag>> original) {
        Optional<CompoundTag> loaded = original.call(list, player);
        VBP_NEW_PLAYER.set(loaded.isEmpty());
        return loaded;
    }

    @ModifyVariable(method = "placeNewPlayer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;setServerLevel(Lnet/minecraft/server/level/ServerLevel;)V"), ordinal = 1)
    private ServerLevel vbp$spawnLevel(ServerLevel level, @Local(argsOnly = true) ServerPlayer player) {
        boolean isNew = VBP_NEW_PLAYER.get();
        VBP_NEW_PLAYER.set(false);
        if (!isNew || !ParityConfig.NATIVE_SPAWN_ROTATION.get()) {
            return level;
        }
        WorldSpawn.RespawnData data = WorldSpawn.get(server);
        ServerLevel target = WorldSpawn.level(server);
        if (target.dimension().equals(Level.OVERWORLD) && data.dimension().equals(Level.OVERWORLD)) {
            player.moveTo(player.getX(), player.getY(), player.getZ(), data.yaw(), data.pitch());
            return level;
        }
        Vec3 pos = player.adjustSpawnLocation(target, data.pos()).getBottomCenter();
        player.moveTo(pos.x, pos.y, pos.z, data.yaw(), data.pitch());
        return target;
    }
}
