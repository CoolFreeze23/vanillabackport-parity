package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinArmPose;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Piglin details of the current game.
 * <ul>
 * <li>HOS-P09: the native baby box (0.49 x 0.98, eye 0.78, seat 0.1875).</li>
 * <li>HOS-P14: native canReplaceCurrentItem wants #piglin_loved and #piglin_preferred_weapons (adults only; 1.21.1
 * hard-codes the crossbow, also for babies), then falls back to Mob's native comparison.</li>
 * <li>HOS-P16: the crossbow-hold pose is "holding a loaded crossbow", not "aggressive with any crossbow".</li>
 * </ul>
 */
@Mixin(Piglin.class)
public abstract class PiglinNativeMixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBaby(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        EntityDimensions dimensions = NativeBabyDimensions.of((Piglin) (Object) this);
        if (dimensions != null) {
            cir.setReturnValue(dimensions);
        }
    }

    @Inject(method = "canReplaceCurrentItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void vbp$nativePickup(ItemStack candidate, ItemStack existing, CallbackInfoReturnable<Boolean> cir) {
        if (UndeadParity.nativeItemPickup(candidate, existing)) {
            cir.setReturnValue(UndeadParity.piglinCanReplaceCurrentItem((Piglin) (Object) this, candidate, existing));
        }
    }

    @ModifyReturnValue(method = "getArmPose", at = @At("RETURN"))
    private PiglinArmPose vbp$loadedCrossbowPose(PiglinArmPose original) {
        if ((original != PiglinArmPose.CROSSBOW_HOLD && original != PiglinArmPose.DEFAULT) || !UndeadParity.on(ParityConfig.NATIVE_PIGLIN_ARM_POSE)) {
            return original;
        }
        Piglin self = (Piglin) (Object) this;
        return self.isHolding(Items.CROSSBOW) && CrossbowItem.isCharged(self.getWeaponItem()) ? PiglinArmPose.CROSSBOW_HOLD : PiglinArmPose.DEFAULT;
    }
}
