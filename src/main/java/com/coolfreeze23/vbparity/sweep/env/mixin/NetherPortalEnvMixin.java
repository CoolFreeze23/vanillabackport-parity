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
import net.minecraft.world.level.block.NetherPortalBlock;

/** Native NetherPortalBlock.randomTick: zombified piglins spawn where {@code gameplay/nether_portal_spawns_piglin} holds. */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalEnvMixin {
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;natural()Z"))
    private boolean vbparity$spawnsPiglin(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(type) : system.getValue(EnvAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, pos);
    }
}
