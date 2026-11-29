package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.NativePhantomCountEvent;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-C17: NeoForge rolls the phantom group size for every player before the sky, difficulty and insomnia checks
 * ({@code EventHooks.firePlayerSpawnPhantoms}); the current game rolls {@code 1 + nextInt(difficulty + 1)} only once a
 * spawn block is found. Here the event is posted with a placeholder count of 1 and no draw; if no listener sets a
 * count, the size is rolled at the native place. A listener that sets one keeps it (then the draw is skipped, as with
 * NeoForge).
 */
@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/event/EventHooks;firePlayerSpawnPhantoms(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Lnet/neoforged/neoforge/event/entity/player/PlayerSpawnPhantomsEvent;"))
    private PlayerSpawnPhantomsEvent vbp$noEarlyRoll(ServerPlayer player, ServerLevel level, BlockPos pos, Operation<PlayerSpawnPhantomsEvent> original) {
        if (!ParityConfig.NATIVE_PHANTOM_SPAWNER_RNG.get()) {
            return original.call(player, level, pos);
        }
        NativePhantomCountEvent event = new NativePhantomCountEvent(player);
        NeoForge.EVENT_BUS.post(event);
        return event;
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/event/entity/player/PlayerSpawnPhantomsEvent;getPhantomsToSpawn()I"))
    private int vbp$rollHere(PlayerSpawnPhantomsEvent event, Operation<Integer> original, @Local(argsOnly = true) ServerLevel level,
                             @Local(ordinal = 0) BlockPos playerPos) {
        if (event instanceof NativePhantomCountEvent nativeEvent && !nativeEvent.countSet()) {
            return 1 + level.random.nextInt(level.getCurrentDifficultyAt(playerPos).getDifficulty().getId() + 1);
        }
        return original.call(event);
    }
}
