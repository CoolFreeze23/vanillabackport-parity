package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.NativeConversion;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native lightning on a villager converts with {@code ConversionParams.single(this, false, false)} before the witch
 * runs {@code finalizeSpawn} (so the left-handed roll of the witch wins), and adds only the witch. The NeoForge
 * coremod turns {@code witch.finalizeSpawn} into {@code EventHooks.finalizeMobSpawn}, so that call is wrapped.
 */
@Mixin(Villager.class)
public abstract class VillagerWitchConversionMixin {
    @WrapOperation(method = "thunderHit", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/event/EventHooks;finalizeMobSpawn(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/world/entity/MobSpawnType;Lnet/minecraft/world/entity/SpawnGroupData;)Lnet/minecraft/world/entity/SpawnGroupData;"))
    private SpawnGroupData vbp$nativeConversion(Mob witch, ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data,
                                               Operation<SpawnGroupData> original) {
        if (NativeConversion.enabled()) {
            NativeConversion.single((Villager) (Object) this, witch, false, false);
        }
        return original.call(witch, level, difficulty, reason, data);
    }

    @WrapOperation(method = "thunderHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void vbp$addOnlyTheWitch(ServerLevel level, Entity witch, Operation<Void> original) {
        if (NativeConversion.enabled()) {
            level.addFreshEntity(witch);
        } else {
            original.call(level, witch);
        }
    }
}
