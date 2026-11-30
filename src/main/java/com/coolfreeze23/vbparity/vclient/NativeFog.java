package com.coolfreeze23.vbparity.vclient;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;

/**
 * CL-05/CL-07: native 26.2 fog on the 1.21.1 fog uniforms. Native fog is the larger of two linear ramps: an
 * environmental one on the spherical distance (FogEnvironment: atmospheric 0..1024 with rain fog, Nether 10..96, boss
 * fog at most 10..96, water/lava/powder snow/blindness/darkness their own) and a render-distance one on the
 * cylindrical distance ({@code renderDistance - clamp(renderDistance / 10, 4, 64)} to {@code renderDistance}). The sky
 * uses {@code max(linear(spherical, 0, skyEnd), step(cylindrical, skyEnd))}.
 * <p>The 1.21.1 FogStart/FogEnd/FogShape uniforms carry one ramp and the {@code FogExtraStart/End/Shape} uniforms of the
 * rewritten shaders in the {@code native_fog} pack carry the other. Shaders that were not rewritten keep only the
 * 1.21.1 ramp (which stays the render-distance one outdoors), so other mods' shaders never lose their fog.
 */
public final class NativeFog {
    private NativeFog() {
    }

    public static final float NONE = 1.0E30F;
    public static float extraStart = NONE;
    public static float extraEnd = NONE;
    public static int extraShape = 0;
    private static float rainFogMultiplier;

    public static void clearExtra() {
        extraStart = NONE;
        extraEnd = NONE;
        extraShape = 0;
    }

    /** Called at the end of 1.21.1 {@code FogRenderer.setupFog}. */
    public static void setupFog(Camera camera, FogRenderer.FogMode mode, float farPlaneDistance, boolean shouldCreateFog, float partialTick) {
        clearExtra();
        if (!ParityConfig.NATIVE_FOG.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        Entity entity = camera.getEntity();
        FogType fluid = camera.getFluidInCamera();
        boolean boss = mc.gui.getBossOverlay().shouldCreateWorldFog();
        boolean nether = NativeEnvironment.kind(level) == NativeEnvironment.Kind.NETHER;
        float renderDistance = mc.gameRenderer.getRenderDistance();
        if (mode == FogRenderer.FogMode.FOG_TERRAIN) {
            updateRainFogState(camera, level, mc.getTimer().getGameTimeDeltaTicks(), partialTick);
        }

        float envStart;
        float envEnd;
        float skyEnd;
        boolean effectFog = entity instanceof LivingEntity living
            && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
        if (fluid == FogType.LAVA || fluid == FogType.POWDER_SNOW || effectFog) {
            if (mode == FogRenderer.FogMode.FOG_SKY) {
                // 1.21.1 already computed the native sky end for these (lava/powder: env end; blindness 0.8x; darkness 1x).
                skyEnd = RenderSystem.getShaderFogEnd();
                setSky(skyEnd);
                return;
            }
            envStart = RenderSystem.getShaderFogStart();
            envEnd = RenderSystem.getShaderFogEnd();
        } else if (fluid == FogType.WATER) {
            envStart = -8.0F;
            envEnd = 96.0F;
            if (entity instanceof LocalPlayer player) {
                envEnd *= Math.max(0.25F, player.getWaterVision());
                if (player.level().getBiome(player.blockPosition()).is(BiomeTags.HAS_CLOSER_WATER_FOG)) {
                    envEnd *= 0.85F;
                }
            }
            if (mode == FogRenderer.FogMode.FOG_SKY) {
                setSky(envEnd);
                return;
            }
        } else {
            if (shouldCreateFog && !nether && !boss) {
                // A modded dimension's own "foggy" effects: no native counterpart, keep the 1.21.1 fog.
                return;
            }
            envStart = nether ? 10.0F : 0.0F;
            envEnd = nether ? 96.0F : 1024.0F;
            float skyFogEnd = 512.0F;
            // Native camera probe of minecraft:visual/fog_start_distance, fog_end_distance, sky_fog_end_distance
            // (environment-attribute system); null when 1.21.1 applies, then the native defaults above.
            Float start = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.FOG_START_DISTANCE, partialTick);
            Float end = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.FOG_END_DISTANCE, partialTick);
            Float sky = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_FOG_END_DISTANCE, partialTick);
            envStart = start != null ? start : envStart;
            envEnd = end != null ? end : envEnd;
            skyFogEnd = sky != null ? sky : skyFogEnd;
            envStart = envStart + -160.0F * rainFogMultiplier;
            float minRainFogEnd = Math.min(96.0F, envEnd);
            envEnd = Math.max(minRainFogEnd, envEnd + -256.0F * rainFogMultiplier);
            skyEnd = Math.min(renderDistance, skyFogEnd);
            if (boss) {
                envStart = Math.min(envStart, 10.0F);
                envEnd = Math.min(envEnd, 96.0F);
                skyEnd = envEnd;
            }
            if (mode == FogRenderer.FogMode.FOG_SKY) {
                setSky(skyEnd);
                return;
            }
        }
        // Terrain: environmental ramp (spherical) on the 1.21.1 uniforms, render-distance ramp (cylindrical) as the extra.
        float span = Mth.clamp(renderDistance / 10.0F, 4.0F, 64.0F);
        if (fluid == FogType.NONE && !effectFog && !shouldCreateFog) {
            // Outdoors the 1.21.1 uniforms already hold the render-distance ramp; keep it there (for shaders that were
            // not rewritten) and put the environmental haze in the extra ramp.
            RenderSystem.setShaderFogStart(renderDistance - span);
            RenderSystem.setShaderFogEnd(renderDistance);
            RenderSystem.setShaderFogShape(FogShape.CYLINDER);
            extraStart = envStart;
            extraEnd = envEnd;
            extraShape = FogShape.SPHERE.getIndex();
        } else {
            RenderSystem.setShaderFogStart(envStart);
            RenderSystem.setShaderFogEnd(envEnd);
            RenderSystem.setShaderFogShape(FogShape.SPHERE);
            extraStart = renderDistance - span;
            extraEnd = renderDistance;
            extraShape = FogShape.CYLINDER.getIndex();
        }
    }

    private static void setSky(float skyEnd) {
        RenderSystem.setShaderFogStart(0.0F);
        RenderSystem.setShaderFogEnd(skyEnd);
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
        extraStart = skyEnd;
        extraEnd = skyEnd;
        extraShape = FogShape.CYLINDER.getIndex();
    }

    /** Native AtmosphericFogEnvironment.updateRainFogState, stepped once per frame with the frame's game-time delta. */
    private static void updateRainFogState(Camera camera, ClientLevel level, float deltaTicks, float partialTicks) {
        BlockPos pos = camera.getBlockPosition();
        boolean rainsInBiome = level.getBiome(pos).value().hasPrecipitation();
        float skyLightMultiplier = Mth.clamp((level.getLightEngine().getLayerListener(LightLayer.SKY).getLightValue(pos) - 8.0F) / 7.0F, 0.0F, 1.0F);
        float target = level.getRainLevel(partialTicks) * skyLightMultiplier * (rainsInBiome ? 1.0F : 0.5F);
        rainFogMultiplier = rainFogMultiplier + (target - rainFogMultiplier) * deltaTicks * 0.2F;
    }
}
