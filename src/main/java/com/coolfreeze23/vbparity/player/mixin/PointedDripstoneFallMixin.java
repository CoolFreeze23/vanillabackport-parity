package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** VP-MV01 step 4: landing on a stalagmite tip adds 2.5 to the fall distance natively (1.21.1: 2.0). */
@Mixin(PointedDripstoneBlock.class)
public abstract class PointedDripstoneFallMixin {
    @ModifyConstant(method = "fallOn", constant = @Constant(floatValue = 2.0F, ordinal = 0))
    private float vbp$stalagmiteExtra(float value) {
        return ParityConfig.NATIVE_FALL_DAMAGE.get() ? 2.5F : value;
    }
}
