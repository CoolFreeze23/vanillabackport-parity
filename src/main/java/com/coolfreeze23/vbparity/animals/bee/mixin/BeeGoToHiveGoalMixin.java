package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.BeeForaging;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** PAS-FA-03: native hive travel: range check, 2400-tick limit, reach 1 within 3 blocks, no level-random draw. */
@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeeGoToHiveGoal")
public abstract class BeeGoToHiveGoalMixin {
    @Shadow
    @Final
    Bee this$0;

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int vbp$noDraw(RandomSource random, int bound, Operation<Integer> original) {
        return BeeForaging.on() ? 0 : original.call(random, bound);
    }

    @ModifyReturnValue(method = "canBeeUse", at = @At("RETURN"))
    private boolean vbp$inRange(boolean result) {
        if (!result || !BeeForaging.on()) {
            return result;
        }
        BeeAccess bee = (BeeAccess) this.this$0;
        return !bee.vbp$isTooFarAway(bee.vbp$hivePos());
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 600))
    private int vbp$travelLimit(int ticks) {
        return BeeForaging.on() ? 2400 : ticks;
    }

    @ModifyArg(
        method = "pathfindDirectlyTowards",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/navigation/PathNavigation;moveTo(DDDID)Z"),
        index = 3
    )
    private int vbp$closeEnough(int accuracy, @Local(argsOnly = true) BlockPos pos) {
        return BeeForaging.on() ? (((BeeAccess) this.this$0).vbp$closerThan(pos, 3) ? 1 : 2) : accuracy;
    }
}
