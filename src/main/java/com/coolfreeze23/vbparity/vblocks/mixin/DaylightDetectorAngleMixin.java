package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.NativeSunAngle;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace D-NEW-7: native DaylightDetectorBlock reads the SUN_ANGLE environment attribute (overworld day timeline,
 * cubic-bezier easing); 1.21.1 uses the old DimensionType.timeOfDay curve. Fixed-time dimensions keep the 1.21.1
 * value (native: attribute default 0; the End reads 0 either way, the Nether has no sky light).
 */
@Mixin(DaylightDetectorBlock.class)
public abstract class DaylightDetectorAngleMixin {
    @WrapOperation(method = "updateSignalStrength", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getSunAngle(F)F"))
    private static float vbp$nativeSunAngle(Level level, float partialTick, Operation<Float> original) {
        if (ParityConfig.NATIVE_DAYLIGHT_DETECTOR.get() && !level.dimensionType().hasFixedTime()) {
            return NativeSunAngle.radians(level);
        }
        return original.call(level, partialTick);
    }
}
