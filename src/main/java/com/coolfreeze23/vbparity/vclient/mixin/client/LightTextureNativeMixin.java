package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.NativeEnvironment;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-06: the native lightmap (shaders/core/lightmap.fsh + LightmapRenderStateExtractor) computed on the CPU into the
 * 1.21.1 light texture, for the overworld and the Nether. Block light: {@code gb(block) * (flicker + 1.4)} tinted
 * {@code mix(#FFD88C, white, 0.9 * (2b - 1)^2)}; sky light: {@code skyColor * gb(sky) * skyFactor} with the day timeline
 * (factor 1 to 0.24, colour white to #7A7AFF) and the rain/thunder layers; ambient {@code max(ambient, #999999 * nightVision)}
 * (#0A0A0A overworld, #302821 Nether); boss darkening, darkness pulse, then the native {@code notGamma} brightness curve
 * scaled by the largest channel. There is no 4% grey veil any more and full light is pure white. The End and modded
 * dimensions keep the 1.21.1 path (the End is MISC-17's).
 */
@Mixin(LightTexture.class)
public abstract class LightTextureNativeMixin {
    @Shadow
    private boolean updateLightTexture;
    @Shadow
    private float blockLightRedFlicker;
    @Shadow
    @Final
    private NativeImage lightPixels;
    @Shadow
    @Final
    private DynamicTexture lightTexture;
    @Shadow
    @Final
    private GameRenderer renderer;
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    protected abstract float getDarknessGamma(float partialTick);

    @Shadow
    protected abstract float calculateDarknessScale(LivingEntity entity, float gamma, float partialTick);

    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeLightmap(float partialTicks, CallbackInfo ci) {
        if (!this.updateLightTexture || !ParityConfig.NATIVE_LIGHTMAP.get()) {
            return;
        }
        ClientLevel level = this.minecraft.level;
        LocalPlayer player = this.minecraft.player;
        if (level == null || player == null || NativeEnvironment.kind(level) == NativeEnvironment.Kind.OTHER
            || level.effects().forceBrightLightmap()) {
            return;
        }
        ci.cancel();
        this.updateLightTexture = false;
        this.minecraft.getProfiler().push("lightTex");

        float blockFactor = this.blockLightRedFlicker + 1.4F;
        float skyFactor = NativeEnvironment.skyLightFactor(level, partialTicks);
        int skyColor = NativeEnvironment.skyLightColor(level, partialTicks);
        int ambient = NativeEnvironment.ambientLightColor(level, partialTicks);
        int tint = NativeEnvironment.blockLightTint(level, partialTicks);
        int nvColor = NativeEnvironment.nightVisionColor(level, partialTicks);

        float darknessOption = this.minecraft.options.darknessEffectScale().get().floatValue();
        float darknessModifier = this.getDarknessGamma(partialTicks) * darknessOption;
        float brightness = Math.max(0.0F, this.minecraft.options.gamma().get().floatValue() - darknessModifier);
        float darknessScale = this.calculateDarknessScale(player, darknessModifier, partialTicks) * darknessOption;
        float waterVision = player.getWaterVision();
        float nightVision;
        if (player.hasEffect(MobEffects.NIGHT_VISION)) {
            nightVision = GameRenderer.getNightVisionScale(player, partialTicks);
        } else if (waterVision > 0.0F && player.hasEffect(MobEffects.CONDUIT_POWER)) {
            nightVision = waterVision;
        } else {
            nightVision = 0.0F;
        }
        float boss = this.renderer.getDarkenWorldAmount(partialTicks);

        float ambR = Math.max(NativeEnvironment.red(ambient), NativeEnvironment.red(nvColor) * nightVision);
        float ambG = Math.max(NativeEnvironment.green(ambient), NativeEnvironment.green(nvColor) * nightVision);
        float ambB = Math.max(NativeEnvironment.blue(ambient), NativeEnvironment.blue(nvColor) * nightVision);
        float skyR = NativeEnvironment.red(skyColor);
        float skyG = NativeEnvironment.green(skyColor);
        float skyB = NativeEnvironment.blue(skyColor);
        float tintR = NativeEnvironment.red(tint);
        float tintG = NativeEnvironment.green(tint);
        float tintB = NativeEnvironment.blue(tint);

        for (int sky = 0; sky < 16; sky++) {
            float skyLevel = sky / 15.0F;
            float skyBrightness = vbp$brightness(skyLevel) * skyFactor;
            for (int block = 0; block < 16; block++) {
                float blockLevel = block / 15.0F;
                float blockBrightness = vbp$brightness(blockLevel) * blockFactor;
                float mix = 0.9F * (2.0F * blockLevel - 1.0F) * (2.0F * blockLevel - 1.0F);
                float r = ambR + skyR * skyBrightness + Mth.lerp(mix, tintR, 1.0F) * blockBrightness;
                float g = ambG + skyG * skyBrightness + Mth.lerp(mix, tintG, 1.0F) * blockBrightness;
                float b = ambB + skyB * skyBrightness + Mth.lerp(mix, tintB, 1.0F) * blockBrightness;
                r = Mth.lerp(boss, r, r * 0.7F) - darknessScale;
                g = Mth.lerp(boss, g, g * 0.6F) - darknessScale;
                b = Mth.lerp(boss, b, b * 0.6F) - darknessScale;
                r = Mth.clamp(r, 0.0F, 1.0F);
                g = Mth.clamp(g, 0.0F, 1.0F);
                b = Mth.clamp(b, 0.0F, 1.0F);
                float max = Math.max(Math.max(r, g), b);
                if (max > 0.0F) {
                    float inverted = 1.0F - max;
                    float scale = (1.0F - inverted * inverted * inverted * inverted) / max;
                    r = Mth.lerp(brightness, r, r * scale);
                    g = Mth.lerp(brightness, g, g * scale);
                    b = Mth.lerp(brightness, b, b * scale);
                }
                // The native lightmap is a render target: float to unorm8 rounds to nearest.
                int ri = Math.round(Mth.clamp(r, 0.0F, 1.0F) * 255.0F);
                int gi = Math.round(Mth.clamp(g, 0.0F, 1.0F) * 255.0F);
                int bi = Math.round(Mth.clamp(b, 0.0F, 1.0F) * 255.0F);
                this.lightPixels.setPixelRGBA(block, sky, 0xFF000000 | bi << 16 | gi << 8 | ri);
            }
        }
        this.lightTexture.upload();
        this.minecraft.getProfiler().pop();
    }

    @Unique
    private static float vbp$brightness(float level) {
        return level / (4.0F - 3.0F * level);
    }
}
