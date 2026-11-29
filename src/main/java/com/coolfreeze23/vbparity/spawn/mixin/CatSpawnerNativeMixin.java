package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.variants.CatHutSpawn;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.npc.CatSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VARIANTS-21: native 26.2 {@code CatSpawner.spawnCat} runs {@code finalizeSpawn} first, then
 * {@code if (makePersistent) setPersistenceRequired()}, then {@code snapTo(spawnPos)}. The breed is picked while the
 * new cat still stands at (0, 0, 0), so the witch-hut {@code all_black} rule never matches and hut cats get a random
 * breed (vanilla bug MC-147659, which NeoForge 1.21.1 fixes by moving the cat first). With the switch on the move is
 * put back after {@code finalizeSpawn}, and hut cats ({@code spawnInHut}, native {@code makePersistent}) are made
 * persistent by the spawner as native does. NeoForge's coremod turns the {@code cat.finalizeSpawn} call into
 * {@code EventHooks.finalizeMobSpawn}, so that is the call wrapped.
 */
@Mixin(CatSpawner.class)
public abstract class CatSpawnerNativeMixin {
    @Unique
    private BlockPos vbp$spawnPos;

    @WrapOperation(method = "spawnCat", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Cat;moveTo(Lnet/minecraft/core/BlockPos;FF)V"))
    private void vbp$moveAfterFinalize(Cat cat, BlockPos pos, float yRot, float xRot, Operation<Void> original) {
        if (ParityConfig.NATIVE_WITCH_HUT_CATS.get()) {
            this.vbp$spawnPos = pos;
        } else {
            this.vbp$spawnPos = null;
            original.call(cat, pos, yRot, xRot);
        }
    }

    @WrapOperation(method = "spawnCat", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/event/EventHooks;finalizeMobSpawn(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/world/entity/MobSpawnType;Lnet/minecraft/world/entity/SpawnGroupData;)Lnet/minecraft/world/entity/SpawnGroupData;"))
    private SpawnGroupData vbp$nativeOrder(Mob mob, ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data,
                                           Operation<SpawnGroupData> original) {
        SpawnGroupData result = original.call(mob, level, difficulty, reason, data);
        BlockPos pos = this.vbp$spawnPos;
        this.vbp$spawnPos = null;
        if (pos != null && mob instanceof Cat cat) {
            if (CatHutSpawn.active()) {
                cat.setPersistenceRequired();
            }
            cat.moveTo(pos, 0.0F, 0.0F);
        }
        return result;
    }
}
