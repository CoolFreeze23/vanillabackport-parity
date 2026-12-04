package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * RES-ENT-G04: native MoveThroughVillageGoal.canUse sets canOpenDoors(true) after building its paths instead of
 * restoring the old value, so a zombie that walked a village keeps routing through closed wooden doors. 1.21.1 restores
 * the value of GroundPathNavigation.canOpenDoors(), which returns canPassDoors (always true on ground navigation), so
 * this only changes the result for a navigation whose canPassDoors was turned off; it makes the result independent of it.
 */
@Mixin(MoveThroughVillageGoal.class)
public abstract class MoveThroughVillageGoalDoorsMixin {
    @WrapOperation(method = "canUse", at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/navigation/GroundPathNavigation;setCanOpenDoors(Z)V", ordinal = 1),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/navigation/GroundPathNavigation;setCanOpenDoors(Z)V", ordinal = 3)
    })
    private void vbp$leaveDoorsOpen(GroundPathNavigation navigation, boolean value, Operation<Void> original) {
        original.call(navigation, REntity.on(ParityConfig.NATIVE_VILLAGE_WALK_DOORS) || value);
    }
}
