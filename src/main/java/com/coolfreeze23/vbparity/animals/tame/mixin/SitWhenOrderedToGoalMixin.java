package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-TN-12: a pet ordered to sit sits even when untamed. PAS-TN-07: an owner in another dimension counts as absent,
 * so the pet sits (native), now that the owner is found in every dimension.
 */
@Mixin(SitWhenOrderedToGoal.class)
public abstract class SitWhenOrderedToGoalMixin {
    @Shadow
    @Final
    private TamableAnimal mob;

    @ModifyExpressionValue(method = "canUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/TamableAnimal;isTame()Z"))
    private boolean vbp$orderedToSit(boolean tame) {
        return tame || ParityConfig.NATIVE_MOB_DATA.get() && this.mob.isOrderedToSit();
    }

    @ModifyExpressionValue(method = "canUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/TamableAnimal;getOwner()Lnet/minecraft/world/entity/LivingEntity;"))
    private LivingEntity vbp$sameDimension(LivingEntity owner) {
        return owner != null && ParityConfig.NATIVE_PET_OWNER_LOOKUP.get() && owner.level() != this.mob.level() ? null : owner;
    }
}
