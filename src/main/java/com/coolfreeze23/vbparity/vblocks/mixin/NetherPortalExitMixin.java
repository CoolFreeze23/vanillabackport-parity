package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Native NetherPortalBlock (native_portal_exit).
 * <ul>
 * <li>Trace N-NEW-1: when the exit portal's axis differs, native keeps the motion relative (Relative.DELTA with
 * ROTATE_DELTA) and rotates it by the yaw difference (source yaw - (yaw + 90)) with Vec3.yRot, which keeps the
 * entity moving forward; 1.21.1 builds (z, y, -x), which reverses it.</li>
 * <li>Trace N-NEW-2: native getPortalTransitionTime clamps the game rule to at least 0 (1.21.1: 1), so a delay of 0
 * teleports on the first tick.</li>
 * </ul>
 */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalExitMixin {
    @WrapOperation(method = "createDimensionTransition", at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;", ordinal = 0))
    private static Vec3 vbp$rotateDelta(double x, double y, double z, Operation<Vec3> original,
                                        @Local(argsOnly = true, ordinal = 1) Vec3 speed, @Local(argsOnly = true, ordinal = 0) float yRot) {
        if (!ParityConfig.NATIVE_PORTAL_EXIT.get()) {
            return original.call(x, y, z);
        }
        float diff = yRot - (yRot + 90.0F);
        return speed.yRot((float) Math.toRadians(diff));
    }

    @ModifyConstant(method = "getPortalTransitionTime", constant = @Constant(intValue = 1))
    private int vbp$zeroDelay(int min) {
        return ParityConfig.NATIVE_PORTAL_EXIT.get() ? 0 : min;
    }
}
