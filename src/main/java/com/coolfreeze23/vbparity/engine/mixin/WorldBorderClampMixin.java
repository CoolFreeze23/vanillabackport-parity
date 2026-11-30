package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.BorderClip;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ENG-C04: native WorldBorder.clampToBounds is {@code BlockPos.containing(clampVec3ToBound(x, y, z))} (max minus 1.0E-5F). */
@Mixin(WorldBorder.class)
public abstract class WorldBorderClampMixin {
    @Inject(method = "clampToBounds(DDD)Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeClamp(double x, double y, double z, CallbackInfoReturnable<BlockPos> cir) {
        if (ParityConfig.on(ParityConfig.NATIVE_BORDER_CLAMP)) {
            cir.setReturnValue(BlockPos.containing(BorderClip.clampVec3ToBound((WorldBorder) (Object) this, x, y, z)));
        }
    }
}
