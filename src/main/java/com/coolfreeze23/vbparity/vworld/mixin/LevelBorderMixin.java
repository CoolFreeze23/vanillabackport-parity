package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.PerDimensionBorder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * WORLD-22: with its own border a scaled dimension (the Nether) stores its centre in its own coordinates, as native does;
 * 1.21.1 divides the shared overworld centre by the coordinate scale, which would divide it a second time.
 */
@Mixin(Level.class)
public abstract class LevelBorderMixin {
    @Shadow
    @Final
    @Mutable
    private WorldBorder worldBorder;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void vbp$unscaledBorder(CallbackInfo ci) {
        Level self = (Level) (Object) this;
        if (PerDimensionBorder.on() && self.dimensionType().coordinateScale() != 1.0) {
            this.worldBorder = new WorldBorder();
        }
    }
}
