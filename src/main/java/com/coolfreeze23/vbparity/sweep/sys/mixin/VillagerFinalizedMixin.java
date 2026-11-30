package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.sweep.sys.VillagerDataFinalized;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-32 {@code VillagerDataFinalized} on villagers (26.2 {@code Villager}, {@code VillagerDataHolder.finalizeVillagerType}):
 * <ul>
 * <li>Loaded villagers with villager data (every 1.21.1 save, structure templates, commands) or the key are finalized;
 * the key is saved.</li>
 * <li>{@code finalizeSpawn}, for every spawn reason, gives an unfinalized villager its biome's type and finalizes it.
 * 1.21.1 retyped only for command, spawn egg, spawner and dispenser spawns, and also retyped finalized ones there.</li>
 * <li>Bred babies are finalized (they keep the type rolled in getBreedOffspring).</li>
 * </ul>
 * Gated by {@code native_villager_type_finalize}, shared with the zombie villager half.
 */
@Mixin(Villager.class)
public abstract class VillagerFinalizedMixin implements VillagerDataFinalized {
    @Unique
    private boolean vbp$finalized;

    @Override
    public boolean vbp$villagerDataFinalized() {
        return this.vbp$finalized;
    }

    @Override
    public void vbp$setVillagerDataFinalized(boolean finalized) {
        this.vbp$finalized = finalized;
    }

    @Unique
    private static boolean vbp$on() {
        return ParityConfig.on(ParityConfig.NATIVE_VILLAGER_TYPE_FINALIZE);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readFinalized(CompoundTag tag, CallbackInfo ci) {
        if (tag.getBoolean("VillagerDataFinalized") || tag.contains("VillagerData", Tag.TAG_COMPOUND)) {
            this.vbp$finalized = true;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveFinalized(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("VillagerDataFinalized", this.vbp$finalized);
    }

    /** Native: the type comes from finalizeVillagerType, not the 1.21.1 reason list. */
    @WrapWithCondition(method = "finalizeSpawn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/npc/Villager;setVillagerData(Lnet/minecraft/world/entity/npc/VillagerData;)V", ordinal = 1))
    private boolean vbp$skipReasonRetype(Villager self, VillagerData data) {
        return !vbp$on();
    }

    /** Native VillagerDataHolder.finalizeVillagerType, after the breeding profession reset (native order). */
    @Inject(method = "finalizeSpawn", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETSTATIC,
        target = "Lnet/minecraft/world/entity/MobSpawnType;STRUCTURE:Lnet/minecraft/world/entity/MobSpawnType;"))
    private void vbp$finalizeType(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData data,
                                  CallbackInfoReturnable<SpawnGroupData> cir) {
        if (vbp$on() && !this.vbp$finalized) {
            Villager self = (Villager) (Object) this;
            self.setVillagerData(self.getVillagerData().setType(VillagerType.byBiome(level.getBiome(self.blockPosition()))));
            this.vbp$finalized = true;
        }
    }

    /** Native getBreedOffspring: the baby's type is final. */
    @ModifyExpressionValue(method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/npc/Villager;", at = @At(value = "NEW",
        target = "(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/npc/VillagerType;)Lnet/minecraft/world/entity/npc/Villager;"))
    private Villager vbp$babyFinalized(Villager baby) {
        ((VillagerDataFinalized) baby).vbp$setVillagerDataFinalized(true);
        return baby;
    }
}
