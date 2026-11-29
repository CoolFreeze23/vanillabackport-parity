package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * HOS-S04 ({@code native_end_ambient_light}): on the server, brightness in the End uses the current game's ambient light
 * 0.25 (1.21.1's End type has 0.0). The dimension type itself is left alone because the 1.21.1 client light map reads
 * it. (HOS-S03, sky darkening, is the world slice's {@code native_sky_darken}.)
 */
@Mixin(Level.class)
public abstract class LevelLightMixin {
    @Shadow
    public abstract DimensionType dimensionType();

    @Shadow
    public abstract Holder<DimensionType> dimensionTypeRegistration();

    @Shadow
    public abstract boolean isClientSide();

    /** Overrides {@code LevelReader.getLightLevelDependentMagicValue}; outside the End it is the same formula. */
    public float getLightLevelDependentMagicValue(BlockPos pos) {
        float f = (float) ((Level) (Object) this).getMaxLocalRawBrightness(pos) / 15.0F;
        float f1 = f / (4.0F - 3.0F * f);
        float ambient = this.dimensionType().ambientLight();
        if (!this.isClientSide() && ambient == 0.0F && this.dimensionTypeRegistration().is(BuiltinDimensionTypes.END)
            && ParityConfig.NATIVE_END_AMBIENT_LIGHT.get()) {
            ambient = 0.25F;
        }
        return Mth.lerp(ambient, f1, 1.0F);
    }
}
