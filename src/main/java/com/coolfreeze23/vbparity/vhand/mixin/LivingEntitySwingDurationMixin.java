package com.coolfreeze23.vbparity.vhand.mixin;

import com.blackgear.vanillabackport.common.level.components.SwingAnimation;
import com.coolfreeze23.vbparity.vhand.NativeHand;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native LivingEntity.getCurrentSwingDuration: the base is the swing_animation duration of the item in the swinging
 * hand for every swing type (default 6). VanillaBackport only used it for stab swings, so a whack or none swing with a
 * custom duration kept 6 ticks.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySwingDurationMixin {
    @Shadow
    public net.minecraft.world.InteractionHand swingingArm;

    @ModifyExpressionValue(method = "getCurrentSwingDuration", at = @At(value = "CONSTANT", args = "intValue=6"))
    private int vbp$itemSwingDuration(int original) {
        if (!NativeHand.on()) {
            return original;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        InteractionHand hand = this.swingingArm != null ? this.swingingArm : InteractionHand.MAIN_HAND;
        return SwingAnimation.get(self.getItemInHand(hand)).duration();
    }
}
