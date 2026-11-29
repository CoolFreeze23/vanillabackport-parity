package com.coolfreeze23.vbparity.rng.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * MISC-27 (cloud fog): the current game's FogData.cloudEnd. FogRenderer.setupFog runs the first applicable fog
 * environment in the order lava, powder snow, blindness, darkness, water, atmospheric:
 * <ul>
 * <li>lava: spectator renderDistance * 0.5, fire resistance 5, else 1;</li>
 * <li>powder snow: spectator renderDistance * 0.5, else 2;</li>
 * <li>blindness: 0.8 * (infinite ? 5 : lerp(min(1, duration / 20), renderDistance, 5));</li>
 * <li>darkness: lerp(blendFactor, renderDistance, 15);</li>
 * <li>water: visual/water_fog_end_distance (96, x0.85 in swamps and mangrove swamps) sampled by the camera's
 * attribute probe, times max(0.25, waterVision) for the local player;</li>
 * <li>atmospheric: min(cloudRange * 16, visual/cloud_fog_end_distance 2048); with boss world fog the environmental
 * end, min(fog_end_distance, 96) = 96 for every vanilla dimension.</li>
 * </ul>
 * renderDistance is the effective render distance in blocks. The water value goes through a copy of the native
 * EnvironmentAttributeProbe: Gaussian biome weights taken at each client tick at the camera position, folded per
 * source with a float lerp (EnvironmentAttributeMap.EMPTY, the End biomes' map, is one shared source), and lerped
 * between the last two ticks by the partial tick.
 */
@EventBusSubscriber(modid = "vbparity", value = Dist.CLIENT)
public final class CloudFogEnd {
    private static final double[] KERNEL = {0.0, 1.0, 4.0, 6.0, 4.0, 1.0, 0.0};
    /** 26.2 biomes without attributes; they share EnvironmentAttributeMap.EMPTY, so the interpolator merges them. */
    private static final Set<ResourceLocation> EMPTY_ATTRIBUTE_BIOMES = Set.of(
        ResourceLocation.withDefaultNamespace("the_end"), ResourceLocation.withDefaultNamespace("end_barrens"),
        ResourceLocation.withDefaultNamespace("end_highlands"), ResourceLocation.withDefaultNamespace("end_midlands"),
        ResourceLocation.withDefaultNamespace("small_end_islands"));
    private static final Object EMPTY = new Object();
    private static final float WATER_FOG_END = 96.0F;

    /** Sources of the last probe tick: key (biome or EMPTY) to {weight, value}, in first-seen order. */
    private static final Map<Object, double[]> SOURCES = new LinkedHashMap<>();
    private static ClientLevel probeLevel;
    private static boolean probing;
    private static float lastWater;
    private static Float newWater;

    private CloudFogEnd() {
    }

    public static float compute(Minecraft minecraft, int cloudRange, float partialTick) {
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Entity entity = camera.getEntity();
        FogType fogType = camera.getFluidInCamera();
        float renderDistance = minecraft.options.getEffectiveRenderDistance() * 16;
        if (fogType == FogType.LAVA) {
            if (entity != null && entity.isSpectator()) {
                return renderDistance * 0.5F;
            }
            return entity instanceof LivingEntity living && living.hasEffect(MobEffects.FIRE_RESISTANCE) ? 5.0F : 1.0F;
        }
        if (fogType == FogType.POWDER_SNOW) {
            return entity != null && entity.isSpectator() ? renderDistance * 0.5F : 2.0F;
        }
        if (entity instanceof LivingEntity living) {
            MobEffectInstance blindness = living.getEffect(MobEffects.BLINDNESS);
            if (blindness != null) {
                float distance = blindness.isInfiniteDuration() ? 5.0F
                    : Mth.lerp(Math.min(1.0F, blindness.getDuration() / 20.0F), renderDistance, 5.0F);
                return distance * 0.8F;
            }
            MobEffectInstance darkness = living.getEffect(MobEffects.DARKNESS);
            if (darkness != null) {
                return Mth.lerp(darkness.getBlendFactor(living, partialTick), renderDistance, 15.0F);
            }
        }
        if (fogType == FogType.WATER) {
            float end = waterFogEnd(partialTick);
            if (entity instanceof LocalPlayer player) {
                end *= Math.max(0.25F, player.getWaterVision());
            }
            return end;
        }
        if (minecraft.gui.getBossOverlay().shouldCreateWorldFog()) {
            return 96.0F;
        }
        return Math.min((float) (cloudRange * 16), 2048.0F);
    }

    // ------------------------------------------------------------------ EnvironmentAttributeProbe copy

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Camera camera = minecraft.gameRenderer.getMainCamera();
        ClientLevel level = minecraft.level;
        if (level != probeLevel) {
            probeLevel = level;
            probing = false;
            newWater = null;
            SOURCES.clear();
        }
        if (level == null || camera.getEntity() == null) {
            return;
        }
        // ValueProbe.tick: a value nobody read during the last tick is dropped; otherwise it becomes the last value.
        if (probing) {
            if (newWater == null) {
                probing = false;
            } else {
                lastWater = newWater;
                newWater = null;
            }
        }
        sample(level, camera.getPosition());
    }

    private static float waterFogEnd(float partialTick) {
        if (!probing) {
            float value = waterFromSources();
            lastWater = value;
            newWater = value;
            probing = true;
        }
        if (newWater == null) {
            newWater = waterFromSources();
        }
        return Mth.lerp(partialTick, lastWater, newWater);
    }

    /** SpatialAttributeInterpolator.applyAttributeLayer for visual/water_fog_end_distance over the sampled sources. */
    private static float waterFromSources() {
        if (SOURCES.isEmpty()) {
            return WATER_FOG_END;
        }
        Float result = null;
        double accumulated = 0.0;
        for (double[] source : SOURCES.values()) {
            float value = (float) source[1];
            accumulated += source[0];
            if (result == null) {
                result = value;
            } else {
                result = Mth.lerp((float) (source[0] / accumulated), result, value);
            }
        }
        return Math.max(0.0F, result);
    }

    private static void sample(ClientLevel level, Vec3 cameraPosition) {
        SOURCES.clear();
        Vec3 position = cameraPosition.scale(0.25).subtract(0.5, 0.5, 0.5);
        int baseX = Mth.floor(position.x);
        int baseY = Mth.floor(position.y);
        int baseZ = Mth.floor(position.z);
        double relX = position.x - baseX;
        double relY = position.y - baseY;
        double relZ = position.z - baseZ;
        BiomeManager biomes = level.getBiomeManager();
        for (int z = 0; z < 6; z++) {
            double weightZ = Mth.lerp(relZ, KERNEL[z + 1], KERNEL[z]);
            for (int x = 0; x < 6; x++) {
                double weightX = Mth.lerp(relX, KERNEL[x + 1], KERNEL[x]);
                for (int y = 0; y < 6; y++) {
                    double weightY = Mth.lerp(relY, KERNEL[y + 1], KERNEL[y]);
                    Holder<Biome> biome = biomes.getNoiseBiomeAtQuart(baseX - 2 + x, baseY - 2 + y, baseZ - 2 + z);
                    double weight = weightX * weightY * weightZ;
                    Object key = biome.unwrapKey().filter(k -> EMPTY_ATTRIBUTE_BIOMES.contains(k.location())).isPresent() ? EMPTY : biome;
                    double[] source = SOURCES.get(key);
                    if (source == null) {
                        SOURCES.put(key, new double[] {weight, waterValue(biome)});
                    } else {
                        source[0] += weight;
                    }
                }
            }
        }
    }

    /** Native biome water_fog_end_distance: swamp and mangrove swamp multiply the default 96 by 0.85. */
    private static float waterValue(Holder<Biome> biome) {
        return biome.is(BiomeTags.HAS_CLOSER_WATER_FOG) ? WATER_FOG_END * 0.85F : WATER_FOG_END;
    }
}
