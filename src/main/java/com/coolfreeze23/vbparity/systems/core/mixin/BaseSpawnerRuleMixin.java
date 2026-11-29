package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.NativeRules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-10: native {@code if (isNearPlayer(level, pos) && level.isSpawnerBlockEnabled())}. */
@Mixin(BaseSpawner.class)
public abstract class BaseSpawnerRuleMixin {
    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BaseSpawner;isNearPlayer(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean vbp$spawnerBlocksWork(BaseSpawner spawner, Level level, BlockPos pos, Operation<Boolean> original) {
        return original.call(spawner, level, pos) && NativeRules.spawnerBlocksWork(level);
    }
}
