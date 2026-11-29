package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.village.OminousBanners;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PAS-RD-08: the ominous banner counts in its native and its 1.21.1 form (captains, banner pickup), and a raider
 * wearing the other form wears the current one after loading.
 */
@Mixin(Raider.class)
public abstract class RaiderMixin {
    @WrapOperation(method = "lambda$static$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean vbp$allowedItemsBothForms(ItemStack a, ItemStack b, Operation<Boolean> original, @Local(argsOnly = true) ItemEntity item) {
        return original.call(a, b) || OminousBanners.matchesBanner(a, b, item.registryAccess());
    }

    @WrapOperation(method = {"isCaptain", "pickUpItem"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean vbp$bannerBothForms(ItemStack a, ItemStack b, Operation<Boolean> original) {
        return original.call(a, b) || OminousBanners.matchesBanner(a, b, ((Raider) (Object) this).registryAccess());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$migrateBanner(CompoundTag tag, CallbackInfo ci) {
        OminousBanners.migrate((Raider) (Object) this);
    }
}
