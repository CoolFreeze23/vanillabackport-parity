package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** HOS-C08: native WallClimberNavigation reaches its climb target within the mob's width; NeoForge's MC-94054 fix uses at least 1.0. */
@Mixin(WallClimberNavigation.class)
public abstract class WallClimberArrivalMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(DD)D"))
    private double vbp$ownWidth(double width, double minimum, Operation<Double> original) {
        return ParityConfig.NATIVE_CLIMBER_ARRIVAL.get() ? width : original.call(width, minimum);
    }
}
