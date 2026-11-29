package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.AmphibiousDrowned;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The drowned of the current game.
 * <ul>
 * <li>HOS-Z06: one AmphibiousPathNavigation (native createNavigation) instead of swapping water and ground
 * navigation; it swims (0.01 thrust, swim pose, not pushed by water) only when under water, not merely in water.</li>
 * <li>HOS-Z05: drowned support the door-breaking goal (native Zombie only asks navigation.canNavigateGround(), true for
 * amphibious navigation); see ZombieDrownedDoorsMixin and DoorInteractGoalAmphibiousMixin.</li>
 * <li>HOS-Z07: the thrown trident is the one in the main hand, so its enchantments, loyalty and glint apply.</li>
 * <li>HOS-Z08: reinforcements skip the natural 1-in-15 / 1-in-40 roll, as native checkDrownedSpawnRules does.</li>
 * <li>HOS-Z04: native canReplaceCurrentItem keeps a nautilus shell and otherwise uses Mob's native comparison with
 * #drowned_preferred_weapons.</li>
 * <li>HOS-Z14: no swim pose while riding.</li>
 * </ul>
 */
@Mixin(Drowned.class)
public abstract class DrownedNativeMixin extends Zombie implements AmphibiousDrowned {
    @Unique
    private AmphibiousPathNavigation vbp$amphibious;

    protected DrownedNativeMixin(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    @Unique
    private static boolean vbp$nativeNavigation() {
        return UndeadParity.on(ParityConfig.NATIVE_DROWNED_NAVIGATION);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$amphibiousNavigation(EntityType<? extends Drowned> type, Level level, CallbackInfo ci) {
        this.vbp$amphibious = new AmphibiousPathNavigation(this, level);
        if (vbp$nativeNavigation()) {
            this.navigation = this.vbp$amphibious;
        }
    }

    @Override
    public AmphibiousPathNavigation vbp$amphibiousNavigation() {
        return this.vbp$amphibious;
    }

    @Override
    public void vbp$useAmphibiousNavigation() {
        if (vbp$nativeNavigation() && this.vbp$amphibious != null) {
            this.navigation = this.vbp$amphibious;
        }
    }

    @WrapOperation(method = {"travel", "updateSwimming"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Drowned;isInWater()Z"))
    private boolean vbp$underWater(Drowned self, Operation<Boolean> original) {
        return vbp$nativeNavigation() ? self.isUnderWater() : original.call(self);
    }

    @Inject(method = "updateSwimming", at = @At("TAIL"))
    private void vbp$keepAmphibious(CallbackInfo ci) {
        if (!this.level().isClientSide) {
            this.vbp$useAmphibiousNavigation();
        }
    }

    @ModifyReturnValue(method = "supportsBreakDoorGoal", at = @At("RETURN"))
    private boolean vbp$breaksDoors(boolean original) {
        return original || vbp$nativeNavigation();
    }

    @ModifyArg(method = "performRangedAttack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/ThrownTrident;<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"),
        index = 2)
    private ItemStack vbp$heldTrident(ItemStack plain) {
        ItemStack held = this.getMainHandItem();
        return held.is(Items.TRIDENT) && UndeadParity.on(ParityConfig.NATIVE_DROWNED_TRIDENT) ? held : plain;
    }

    @Inject(method = "checkDrownedSpawnRules", cancellable = true,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Holder;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static void vbp$reinforcementsNeedNoRoll(EntityType<Drowned> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos,
                                                     RandomSource random, CallbackInfoReturnable<Boolean> cir, @Local(ordinal = 0) boolean canMonsterSpawn) {
        if (canMonsterSpawn && spawnType == MobSpawnType.REINFORCEMENT && UndeadParity.on(ParityConfig.NATIVE_SPAWN_DETAILS)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "canReplaceCurrentItem", at = @At("HEAD"), cancellable = true)
    private void vbp$nativePickup(ItemStack candidate, ItemStack existing, CallbackInfoReturnable<Boolean> cir) {
        if (UndeadParity.on(ParityConfig.NATIVE_MOB_ITEM_PICKUP)) {
            cir.setReturnValue(!existing.is(Items.NAUTILUS_SHELL) && UndeadParity.canReplaceCurrentItem(this, candidate, existing));
        }
    }

    @ModifyReturnValue(method = "isVisuallySwimming", at = @At("RETURN"))
    private boolean vbp$noSwimPoseWhileRiding(boolean original) {
        return original && !(this.isPassenger() && UndeadParity.on(ParityConfig.NATIVE_DROWNED_RIDING));
    }
}
