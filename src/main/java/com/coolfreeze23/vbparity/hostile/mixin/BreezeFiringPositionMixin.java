package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.monster.breeze.Breeze;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** HOS-P06: the wind charge spawns at the current game's {@code getFiringYPosition} (y + height / 2 + 0.3), not eye y - 0.4. */
@Mixin(Breeze.class)
public abstract class BreezeFiringPositionMixin {
    @Inject(method = "getSnoutYPosition", at = @At("HEAD"), cancellable = true)
    private void vbp$firingY(CallbackInfoReturnable<Double> cir) {
        if (ParityConfig.NATIVE_BREEZE_SHOOT.get()) {
            Breeze self = (Breeze) (Object) this;
            cir.setReturnValue(self.getY() + self.getBbHeight() / 2.0F + 0.3F);
        }
    }
}
