package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.dimension.DimensionType;

/** Native Entity lava push: 0.007 where {@code gameplay/fast_lava} holds (a dimension value), else 0.0023 (NeoForge's lava fluid type). */
@Mixin(targets = "net.neoforged.neoforge.common.NeoForgeMod$3")
public abstract class LavaMotionEnvMixin {
    @WrapOperation(method = "motionScale", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ultraWarm()Z"))
    private boolean vbparity$fastLava(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) Entity entity) {
        EnvSystem system = EnvRuntime.system(entity.level());
        return system == null ? original.call(type) : system.getDimensionValue(EnvAttributes.FAST_LAVA);
    }
}
