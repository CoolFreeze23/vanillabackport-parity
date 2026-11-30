package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-Z15: native zombie villagers loaded with villager data (structure templates such as the igloo basement,
 * commands, saves) are "finalized": finalizeSpawn keeps their type instead of taking the biome's
 * (VillagerDataHolder.finalizeVillagerType). Saved as VillagerDataFinalized like natively; 1.21.1 ignores the key.
 */
@Mixin(ZombieVillager.class)
public abstract class ZombieVillagerTypeMixin implements com.coolfreeze23.vbparity.sweep.sys.VillagerDataFinalized {
    @Unique
    private boolean vbp$villagerDataFinalized;

    @Override
    public boolean vbp$villagerDataFinalized() {
        return this.vbp$villagerDataFinalized;
    }

    @Override
    public void vbp$setVillagerDataFinalized(boolean finalized) {
        this.vbp$villagerDataFinalized = finalized;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readFinalized(CompoundTag tag, CallbackInfo ci) {
        if (tag.getBoolean("VillagerDataFinalized") || tag.contains("VillagerData", Tag.TAG_COMPOUND)) {
            this.vbp$villagerDataFinalized = true;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveFinalized(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("VillagerDataFinalized", this.vbp$villagerDataFinalized);
    }

    @WrapWithCondition(method = "finalizeSpawn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/monster/ZombieVillager;setVillagerData(Lnet/minecraft/world/entity/npc/VillagerData;)V"))
    private boolean vbp$keepFinalizedType(ZombieVillager self, VillagerData data) {
        return !(this.vbp$villagerDataFinalized && UndeadParity.on(ParityConfig.NATIVE_VILLAGER_TYPE_FINALIZE));
    }

    @Inject(method = "finalizeSpawn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/monster/Zombie;finalizeSpawn(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/world/entity/MobSpawnType;Lnet/minecraft/world/entity/SpawnGroupData;)Lnet/minecraft/world/entity/SpawnGroupData;"))
    private void vbp$markFinalized(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData data,
                                   CallbackInfoReturnable<SpawnGroupData> cir) {
        this.vbp$villagerDataFinalized = true;
    }
}
