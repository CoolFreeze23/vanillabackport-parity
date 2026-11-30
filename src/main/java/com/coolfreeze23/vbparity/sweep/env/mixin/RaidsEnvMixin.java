package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.raid.Raids;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

/** Native Raids.createOrExtendRaid: a raid starts only where {@code gameplay/can_start_raid} holds at the raid position. */
@Mixin(Raids.class)
public abstract class RaidsEnvMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @WrapOperation(method = "createOrExtendRaid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;hasRaids()Z"))
    private boolean vbparity$canStartRaid(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(this.level);
        return system == null ? original.call(type) : system.getValue(EnvAttributes.CAN_START_RAID, pos);
    }
}
