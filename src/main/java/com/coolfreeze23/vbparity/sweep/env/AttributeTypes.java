package com.coolfreeze23.vbparity.sweep.env;

import com.coolfreeze23.vbparity.sweep.env.modifier.AttributeModifier;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.schedule.Activity;

/** Native 26.2 {@code AttributeTypes} (the {@code minecraft:attribute_type} entries, kept as constants here). */
public final class AttributeTypes {
    private AttributeTypes() {
    }

    public static final AttributeType<Boolean> BOOLEAN = AttributeType.ofNotInterpolated("boolean", Codec.BOOL, AttributeModifier.BOOLEAN_LIBRARY);
    public static final AttributeType<NTriState> TRI_STATE = AttributeType.ofNotInterpolated("tri_state", NTriState.CODEC);
    public static final AttributeType<Float> FLOAT = AttributeType.ofInterpolated("float", Codec.FLOAT, AttributeModifier.FLOAT_LIBRARY,
            LerpFunction.ofFloat(), LerpFunction.ofFloat(), value -> value);
    public static final AttributeType<Float> ANGLE_DEGREES = AttributeType.ofInterpolated("angle_degrees", Codec.FLOAT, AttributeModifier.FLOAT_LIBRARY,
            LerpFunction.ofFloat(), LerpFunction.ofDegrees(90.0F), value -> value);
    public static final AttributeType<Integer> RGB_COLOR = AttributeType.ofInterpolated("rgb_color", NArgb.STRING_RGB_COLOR,
            AttributeModifier.RGB_COLOR_LIBRARY, LerpFunction.ofColor());
    public static final AttributeType<Integer> ARGB_COLOR = AttributeType.ofInterpolated("argb_color", NArgb.STRING_ARGB_COLOR,
            AttributeModifier.ARGB_COLOR_LIBRARY, LerpFunction.ofColor());
    public static final AttributeType<Integer> INTEGER = AttributeType.ofInterpolated("integer", Codec.INT, AttributeModifier.INTEGER_LIBRARY,
            LerpFunction.ofInteger(), LerpFunction.ofInteger(), value -> value.intValue());
    public static final AttributeType<NMoonPhase> MOON_PHASE = AttributeType.ofNotInterpolated("moon_phase", NMoonPhase.CODEC);
    public static final AttributeType<Activity> ACTIVITY = AttributeType.ofNotInterpolated("activity", BuiltInRegistries.ACTIVITY.byNameCodec());
    public static final AttributeType<BedRule> BED_RULE = AttributeType.ofNotInterpolated("bed_rule", BedRule.CODEC);
    /** 26.3 bed rule (straw bed; see StrawBedRule). */
    public static final AttributeType<StrawBedRule> STRAW_BED_RULE = AttributeType.ofNotInterpolated("straw_bed_rule", StrawBedRule.CODEC);
    public static final AttributeType<ParticleOptions> PARTICLE = AttributeType.ofNotInterpolated("particle", ParticleTypes.CODEC);
    public static final AttributeType<List<AmbientParticle>> AMBIENT_PARTICLES =
            AttributeType.ofNotInterpolated("ambient_particles", AmbientParticle.CODEC.listOf());
    public static final AttributeType<BackgroundMusic> BACKGROUND_MUSIC = AttributeType.ofNotInterpolated("background_music", BackgroundMusic.CODEC);
    public static final AttributeType<AmbientSounds> AMBIENT_SOUNDS = AttributeType.ofNotInterpolated("ambient_sounds", AmbientSounds.CODEC);
}
