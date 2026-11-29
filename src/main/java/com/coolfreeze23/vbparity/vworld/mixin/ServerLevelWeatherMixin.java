package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.NativeWeather;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** WORLD-06: native advanceWeatherCycle runs the cycle and moves the rain/thunder levels only if canHaveWeather(). */
@Mixin(ServerLevel.class)
public abstract class ServerLevelWeatherMixin {
    @WrapOperation(method = "advanceWeatherCycle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;hasSkyLight()Z"))
    private boolean vbp$canHaveWeather(DimensionType type, Operation<Boolean> original) {
        boolean sky = original.call(type);
        return NativeWeather.endWeatherOn() ? sky && NativeWeather.canHaveWeather((ServerLevel) (Object) this) : sky;
    }
}
