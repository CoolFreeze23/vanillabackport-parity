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
import net.minecraft.world.level.block.RespawnAnchorBlock;

/** Native RespawnAnchorBlock: it works (sets spawn instead of exploding) where {@code gameplay/respawn_anchor_works} holds. */
@Mixin(RespawnAnchorBlock.class)
public abstract class RespawnAnchorEnvMixin {
    @WrapOperation(method = "useWithoutItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/RespawnAnchorBlock;canSetSpawn(Lnet/minecraft/world/level/Level;)Z"))
    private boolean vbparity$anchorWorks(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(level) : system.getValue(EnvAttributes.RESPAWN_ANCHOR_WORKS, pos);
    }
}
