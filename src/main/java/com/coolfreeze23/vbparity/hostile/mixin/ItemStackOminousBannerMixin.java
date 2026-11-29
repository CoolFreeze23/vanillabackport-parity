package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.village.OminousBanners;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-I11: stacks decoded from saves and packets go through this constructor; a legacy ominous banner (gold name)
 * is updated to the current game's form, as its data fixer does.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackOminousBannerMixin {
    @Inject(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V", at = @At("TAIL"))
    private void vbp$fixOminousBanner(Holder<Item> item, int count, DataComponentPatch patch, CallbackInfo ci) {
        if (!patch.isEmpty() && OminousBanners.on()) {
            OminousBanners.fix((ItemStack) (Object) this);
        }
    }
}
