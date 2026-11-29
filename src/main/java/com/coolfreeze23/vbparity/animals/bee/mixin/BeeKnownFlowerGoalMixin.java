package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.BeeForaging;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** PAS-FA-02/03/04: native known-flower travel: back after 600 ticks, 2400-tick limit, no flower check here, no draw. */
@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeeGoToKnownFlowerGoal")
public abstract class BeeKnownFlowerGoalMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int vbp$noDraw(RandomSource random, int bound, Operation<Integer> original) {
        return BeeForaging.on() ? 0 : original.call(random, bound);
    }

    @ModifyConstant(method = "wantsToGoToKnownFlower", constant = @Constant(intValue = 2400))
    private int vbp$returnDelay(int ticks) {
        return BeeForaging.on() ? 600 : ticks;
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 600))
    private int vbp$travelLimit(int ticks) {
        return BeeForaging.on() ? 2400 : ticks;
    }

    @WrapOperation(method = "canBeeUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Bee;isFlowerValid(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean vbp$noFlowerCheck(Bee bee, BlockPos pos, Operation<Boolean> original) {
        return BeeForaging.on() || original.call(bee, pos);
    }
}
