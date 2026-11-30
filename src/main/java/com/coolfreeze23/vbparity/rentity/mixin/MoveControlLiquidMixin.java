package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * RES-ENT-N07: native MoveControl leaves JUMPING when the mob is on the ground or in a liquid (isAffectedByFluids is
 * true for every mob), so a mob that jumped steers again as soon as it is in water or lava.
 */
@Mixin(MoveControl.class)
public abstract class MoveControlLiquidMixin {
    @Shadow
    @Final
    protected Mob mob;

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;onGround()Z"))
    private boolean vbp$liquidEndsJump(boolean onGround) {
        return onGround || REntity.on(ParityConfig.NATIVE_MOVE_CONTROL_LIQUID) && this.mob.isInLiquid();
    }
}
