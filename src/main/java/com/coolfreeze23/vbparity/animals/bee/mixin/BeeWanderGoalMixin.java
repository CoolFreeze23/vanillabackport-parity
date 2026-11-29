package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.BeeForaging;
import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** PAS-FA-03: native wander threshold {@code 48 - (no hive and no flower ? 16 : 24)}. */
@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeeWanderGoal")
public abstract class BeeWanderGoalMixin {
    @Shadow
    @Final
    Bee this$0;

    @ModifyConstant(method = "findPos", constant = @Constant(intValue = 22))
    private int vbp$threshold(int distance) {
        if (!BeeForaging.on()) {
            return distance;
        }
        return 48 - (!this.this$0.hasHive() && !this.this$0.hasSavedFlowerPos() ? 16 : 24);
    }
}
