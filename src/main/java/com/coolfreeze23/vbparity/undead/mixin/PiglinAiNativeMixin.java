package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-P14: native PiglinAi.isWearingSafeArmor reads #piglin_safe_armor in every armour slot; 1.21.1 asks NeoForge's
 * makesPiglinsNeutral (golden ArmorItem material), so datapack edits to the tag did nothing.
 */
@Mixin(PiglinAi.class)
public abstract class PiglinAiNativeMixin {
    @Inject(method = "isWearingGold", at = @At("HEAD"), cancellable = true)
    private static void vbp$safeArmorTag(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (UndeadParity.on(ParityConfig.NATIVE_MOB_ITEM_PICKUP)) {
            cir.setReturnValue(UndeadParity.isWearingSafeArmor(entity));
        }
    }
}
