package com.coolfreeze23.vbparity.animals.water.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PAS-GW-09: native Dolphin.PlayWithItemsGoal sets the MOVE flag. */
@Mixin(targets = "net.minecraft.world.entity.animal.Dolphin$PlayWithItemsGoal")
public abstract class DolphinPlayWithItemsGoalMixin extends Goal {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void vbp$moveFlag(CallbackInfo ci) {
        if (ParityConfig.NATIVE_DOLPHIN_AI.get()) {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }
    }
}
