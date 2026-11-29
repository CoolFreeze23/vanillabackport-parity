package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.village.NativeVillagerTrades;
import com.coolfreeze23.vbparity.village.VillageData;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.gossip.GossipContainer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native (26.2) villager details:
 * PAS-VB-04 baby dimensions, PAS-VB-05 follow range, PAS-VB-06 sneak trading, PAS-VB-07 bred babies skip the spawn roll,
 * PAS-VB-08 the saved loot flag, PAS-VB-09 the villager_picks_up tag, PAS-VB-11 NBT loading resets missing keys,
 * PAS-VT-06 the first-day restock check, PAS-VT-07 data-driven trade sets.
 */
@Mixin(Villager.class)
public abstract class VillagerMixin extends AbstractVillager {
    /** Native {@code Villager.BABY_DIMENSIONS}. */
    @Unique
    private static final EntityDimensions VBP_BABY_DIMENSIONS = EntityDimensions.scalable(0.49F, 0.98F).withEyeHeight(0.63F);

    @Shadow
    private int foodLevel;
    @Shadow
    @Final
    private GossipContainer gossips;
    @Shadow
    private int villagerXp;
    @Shadow
    private boolean assignProfessionWhenSpawned;

    protected VillagerMixin(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    // PAS-VB-04 -------------------------------------------------------------------------------------------------

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return this.isBaby() && ParityConfig.nativeVillagerBabyDimensions() ? VBP_BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    // PAS-VB-05: native villagers have no FOLLOW_RANGE entry (the Mob default 16) and a required path length of 48
    // (animals FollowRanges / PathNavigationRequiredLengthMixin, the one createPath hook). The base is set on the new villager, so the config is read at use time and saved villagers
    // keep the follow range they were saved with (as native keeps it for villagers from older worlds). The navigation
    // was made while the base was 48: its 768 search nodes equal native's floor(max(16, 48) * 16). ---------------------

    @Inject(method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/npc/VillagerType;)V",
        at = @At("TAIL"))
    private void vbp$nativeFollowRange(CallbackInfo ci) {
        if (ParityConfig.nativeVillagerFollowRange()) {
            AttributeInstance followRange = this.getAttribute(Attributes.FOLLOW_RANGE);
            if (followRange != null) {
                followRange.setBaseValue(16.0); // Mob.createMobAttributes
            }
        }
    }

    // PAS-VB-06 -------------------------------------------------------------------------------------------------

    @WrapOperation(method = "mobInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSecondaryUseActive()Z"))
    private boolean vbp$sneakTrades(Player player, Operation<Boolean> original) {
        return !ParityConfig.NATIVE_VILLAGER_SNEAK_TRADE.get() && original.call(player);
    }

    // PAS-VB-07 -------------------------------------------------------------------------------------------------

    // NeoForge's coremod rewrites this call into EventHooks.finalizeMobSpawn at runtime; the plain call is kept as a
    // fallback (require = 0 on both, the GameTest checks that one applies).
    @WrapOperation(method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/npc/Villager;", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/event/EventHooks;finalizeMobSpawn(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/world/entity/MobSpawnType;Lnet/minecraft/world/entity/SpawnGroupData;)Lnet/minecraft/world/entity/SpawnGroupData;"),
        require = 0)
    private SpawnGroupData vbp$noBreedingSpawnRollHook(net.minecraft.world.entity.Mob baby, ServerLevelAccessor level, DifficultyInstance difficulty,
                                                       MobSpawnType type, SpawnGroupData data, Operation<SpawnGroupData> original) {
        // Native getBreedOffspring sets the type and profession NONE (as the BREEDING branch of finalizeSpawn) and stops.
        return ParityConfig.NATIVE_VILLAGER_BREEDING_SPAWN.get() ? null : original.call(baby, level, difficulty, type, data);
    }

    @WrapOperation(method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/npc/Villager;", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/npc/Villager;finalizeSpawn(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/world/entity/MobSpawnType;Lnet/minecraft/world/entity/SpawnGroupData;)Lnet/minecraft/world/entity/SpawnGroupData;"),
        require = 0)
    private SpawnGroupData vbp$noBreedingSpawnRoll(Villager baby, ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type,
                                                   SpawnGroupData data, Operation<SpawnGroupData> original) {
        return ParityConfig.NATIVE_VILLAGER_BREEDING_SPAWN.get() ? null : original.call(baby, level, difficulty, type, data);
    }

    // PAS-VB-08, PAS-VB-11 --------------------------------------------------------------------------------------

    @WrapWithCondition(method = "readAdditionalSaveData", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/npc/Villager;setCanPickUpLoot(Z)V"))
    private boolean vbp$keepLootFlag(Villager self, boolean value, @Local(argsOnly = true) CompoundTag tag) {
        if (!ParityConfig.NATIVE_VILLAGER_LOOT_FLAG.get()) {
            return true;
        }
        if (!tag.contains("CanPickUpLoot", 1)) {
            // Native Mob: getBooleanOr("CanPickUpLoot", false).
            self.setCanPickUpLoot(false);
        }
        return false;
    }

    @Inject(method = "readAdditionalSaveData", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/gossip/GossipContainer;update(Lcom/mojang/serialization/Dynamic;)V"))
    private void vbp$clearGossips(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_VILLAGER_DATA.get()) {
            ((GossipContainerAccessor) this.gossips).vbp$gossips().clear();
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$resetMissingKeys(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_VILLAGER_DATA.get()) {
            if (!tag.contains("FoodLevel", 1)) {
                this.foodLevel = 0;
            }
            if (!tag.contains("Xp", 3)) {
                this.villagerXp = 0;
            }
            if (!tag.contains("AssignProfessionWhenSpawned")) {
                this.assignProfessionWhenSpawned = false;
            }
        }
    }

    // PAS-VB-09 -------------------------------------------------------------------------------------------------

    @WrapOperation(method = "wantsToPickUp", at = @At(value = "INVOKE", target = "Ljava/util/Set;contains(Ljava/lang/Object;)Z", ordinal = 0))
    private boolean vbp$picksUpTag(Set<Item> wanted, Object item, Operation<Boolean> original,
                                    @Local(argsOnly = true) ItemStack stack) {
        return ParityConfig.NATIVE_VILLAGER_DATA.get() ? stack.is(VillageData.VILLAGER_PICKS_UP) : original.call(wanted, item);
    }

    // PAS-VT-06 -------------------------------------------------------------------------------------------------

    @ModifyExpressionValue(method = "shouldRestock", at = @At(value = "FIELD",
        target = "Lnet/minecraft/world/entity/npc/Villager;lastRestockCheckDayTime:J", opcode = Opcodes.GETFIELD, ordinal = 0))
    private long vbp$firstDayIsDayZero(long lastCheck) {
        // Native compares stored day indices and needs lastRestockCheckDay > 0: day 0 never counts.
        return ParityConfig.NATIVE_VILLAGER_TRADES.get() && lastCheck < 24000L ? 0L : lastCheck;
    }

    // PAS-VT-07 -------------------------------------------------------------------------------------------------

    @Inject(method = "updateTrades", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTrades(CallbackInfo ci) {
        if (ParityConfig.NATIVE_VILLAGER_TRADES.get() && this.level() instanceof ServerLevel level
            && NativeVillagerTrades.updateTrades((Villager) (Object) this, level)) {
            ci.cancel();
        }
    }
}
