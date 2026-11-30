package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.blackgear.vanillabackport.common.level.blocks.EyeblossomBlock;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native EyeblossomBlock.tryChangingState: {@code gameplay/eyeblossom_open} at the block, a tri-state whose default keeps
 * the current state (so outside the overworld eyeblossoms no longer close, as VB's "natural night" made them).
 */
@Mixin(EyeblossomBlock.class)
public abstract class EyeblossomEnvMixin {
    @Shadow
    @Final
    private EyeblossomBlock.Type type;

    @WrapOperation(method = "tryChangingState", at = @At(value = "INVOKE",
            target = "Lcom/blackgear/vanillabackport/core/util/WorldUtilities$EnvironmentUtils;isNaturalNight(Lnet/minecraft/world/level/Level;)Z"))
    private boolean vbparity$eyeblossomOpen(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        if (system == null) {
            return original.call(level);
        }
        boolean open = this.type == EyeblossomBlock.Type.fromBoolean(true);
        return system.getValue(EnvAttributes.EYEBLOSSOM_OPEN, pos).toBoolean(open);
    }
}
