package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.ai.goal.EatBlockGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** PAS-FA-01: native grazing chance goes through adjustedTickDelay (1/500 adults, 1/25 lambs, checked every 2 ticks). */
@Mixin(EatBlockGoal.class)
public abstract class SheepGrazingMixin extends Goal {
    @ModifyArg(method = "canUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"), index = 0)
    private int vbp$adjustedDelay(int bound) {
        return ParityConfig.NATIVE_SHEEP_GRAZING.get() ? this.adjustedTickDelay(bound) : bound;
    }
}
