package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.FollowRanges;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PAS-DS-02: native follow range 16 for bees, allays, llamas and trader llamas (after the navigation is built). */
@Mixin(Mob.class)
public abstract class FollowRangeMobMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$nativeFollowRange(EntityType<? extends Mob> type, Level level, CallbackInfo ci) {
        FollowRanges.apply((Mob) (Object) this);
    }
}
