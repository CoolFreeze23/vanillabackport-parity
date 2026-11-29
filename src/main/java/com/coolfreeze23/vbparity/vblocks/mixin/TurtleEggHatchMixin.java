package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TurtleEggBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VBLK-E01: native TurtleEggBlock.shouldUpdateHatchLevel: chance = environment attribute turtle_egg_hatch_chance
 * (overworld day timeline, constant ease: 1.0 from day tick 21062 to 21904, otherwise the default 0.002; the nether
 * and the end have no such track, 0.002), then level.getRandom().nextFloat() &lt; chance, drawn even in the window.
 */
@Mixin(TurtleEggBlock.class)
public abstract class TurtleEggHatchMixin {
    @Inject(method = "shouldUpdateHatchLevel", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeChance(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.NATIVE_RNG_ORDER.get()) {
            return;
        }
        float chance = 0.002F;
        if (!level.dimensionType().hasFixedTime()) {
            long dayTick = Math.floorMod(level.getDayTime(), 24000L);
            if (dayTick >= 21062L && dayTick < 21905L) {
                chance = 1.0F;
            }
        }
        cir.setReturnValue(level.getRandom().nextFloat() < chance);
    }
}
