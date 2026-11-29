package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PAS-VB-11: native {@code AbstractVillager.readAdditionalSaveData} reads {@code Offers} or forgets them. */
@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerMixin {
    @Shadow
    protected MerchantOffers offers;

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$forgetMissingOffers(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_VILLAGER_DATA.get() && !tag.contains("Offers")) {
            this.offers = null;
        }
    }
}
