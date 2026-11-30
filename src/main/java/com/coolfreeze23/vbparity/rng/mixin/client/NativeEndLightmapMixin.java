package com.coolfreeze23.vbparity.rng.mixin.client;

import com.blackgear.vanillabackport.client.api.modules.end_flashes.EndFlashRenderer;
import com.coolfreeze23.vbparity.rng.NativeMth;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MISC-17 (ambient part): the End lightmap is the current game's lightmap.fsh with the End's attribute values, so the
 * ambient floor {@code visual/ambient_light_color #3f473f} that 1.21.1's formula lacks is there too:
 * <pre>
 * block = b / 15, sky = s / 15, brightness(l) = l / (4 - 3l)
 * color = max(ambient #3f473f, nightVisionColor #999999 * nightVision)
 *       + skyLightColor #ac60cd * brightness(sky) * skyFactor (0 + End flash intensity, /3 under boss fog)
 *       + mix(blockLightTint #ffd88c, 1, 0.9 * (2 block - 1)^2) * brightness(block) * (flicker + 1.4)
 * color = mix(color, color * (0.7, 0.6, 0.6), bossDarkening) - darknessScale, clamped,
 *         then mixed toward notGamma(color) by max(0, gamma - darkness blend * darknessEffectScale)
 * </pre>
 * (LightmapRenderStateExtractor + lightmap.fsh). Written to the 16x16 texture with round-to-nearest, as a GPU writes
 * the native render target. Other dimensions keep the 1.21.1 lightmap. The flash part follows VB's
 * {@code end_flash_terrain_visuals} (EndFlashRenderer.calculateLightIntensity returns 0 when it is off).
 */
@Mixin(value = LightTexture.class, priority = 2100)
public abstract class NativeEndLightmapMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private GameRenderer renderer;
    @Shadow @Final private DynamicTexture lightTexture;
    @Shadow @Final private NativeImage lightPixels;
    @Shadow private boolean updateLightTexture;
    @Shadow private float blockLightRedFlicker;

    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeEndLightmap(float partialTicks, CallbackInfo ci) {
        if (!this.updateLightTexture) {
            return;
        }
        ClientLevel level = this.minecraft.level;
        LocalPlayer player = this.minecraft.player;
        if (level == null || player == null || level.effects().skyType() != DimensionSpecialEffects.SkyType.END) {
            return;
        }
        this.updateLightTexture = false;
        this.minecraft.getProfiler().push("lightTex");

        float blockFactor = this.blockLightRedFlicker + 1.4F;
        // Native: sky_light_factor (the End type: 0) plus the End flash; attribute values when the environment system runs.
        Float skyFactorAttr = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level,
                com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_LIGHT_FACTOR, partialTicks);
        float skyFactor = (skyFactorAttr != null ? skyFactorAttr : 0.0F) + EndFlashRenderer.calculateLightIntensity(this.minecraft, partialTicks);
        float brightnessOption = this.minecraft.options.gamma().get().floatValue();
        float darknessOption = this.minecraft.options.darknessEffectScale().get().floatValue();
        MobEffectInstance darkness = player.getEffect(MobEffects.DARKNESS);
        float darknessModifier = (darkness != null ? darkness.getBlendFactor(player, partialTicks) : 0.0F) * darknessOption;
        float brightness = Math.max(0.0F, brightnessOption - darknessModifier);
        float darknessScale = Math.max(0.0F, NativeMth.cos((player.tickCount - partialTicks) * (float) Math.PI * 0.025F) * (0.45F * darknessModifier))
            * darknessOption;
        float waterVision = player.getWaterVision();
        float nightVision;
        if (player.hasEffect(MobEffects.NIGHT_VISION)) {
            MobEffectInstance nv = player.getEffect(MobEffects.NIGHT_VISION);
            nightVision = !nv.endsWithin(200) ? 1.0F : 0.7F + NativeMth.sin((nv.getDuration() - partialTicks) * (float) Math.PI * 0.2F) * 0.3F;
        } else if (waterVision > 0.0F && player.hasEffect(MobEffects.CONDUIT_POWER)) {
            nightVision = waterVision;
        } else {
            nightVision = 0.0F;
        }
        float bossDarkening = this.renderer.getDarkenWorldAmount(partialTicks);

        int ambient = vbp$attr(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.AMBIENT_LIGHT_COLOR, partialTicks, 0xFF3F473F);
        int skyColor = vbp$attr(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_LIGHT_COLOR, partialTicks, 0xFFAC60CD);
        int tint = vbp$attr(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.BLOCK_LIGHT_TINT, partialTicks, 0xFFFFD88C);
        int nvColor = vbp$attr(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.NIGHT_VISION_COLOR, partialTicks, 0xFF999999);
        float ambR = (ambient >> 16 & 0xFF) / 255.0F, ambG = (ambient >> 8 & 0xFF) / 255.0F, ambB = (ambient & 0xFF) / 255.0F;
        float skyR = (skyColor >> 16 & 0xFF) / 255.0F, skyG = (skyColor >> 8 & 0xFF) / 255.0F, skyB = (skyColor & 0xFF) / 255.0F;
        float tintR = (tint >> 16 & 0xFF) / 255.0F, tintG = (tint >> 8 & 0xFF) / 255.0F, tintB = (tint & 0xFF) / 255.0F;
        // Native uses one night vision colour per channel; the vanilla value is grey, as the 1.21.1 port assumed.
        float nvC = (nvColor >> 16 & 0xFF) / 255.0F * nightVision;
        float nvG = (nvColor >> 8 & 0xFF) / 255.0F * nightVision;
        float nvB = (nvColor & 0xFF) / 255.0F * nightVision;

        for (int s = 0; s < 16; s++) {
            for (int b = 0; b < 16; b++) {
                float blockLevel = b / 15.0F;
                float skyLevel = s / 15.0F;
                float blockBrightness = vbp$brightness(blockLevel) * blockFactor;
                float skyBrightness = vbp$brightness(skyLevel) * skyFactor;
                float r = Math.max(ambR, nvC);
                float g = Math.max(ambG, nvG);
                float bl = Math.max(ambB, nvB);
                r += skyR * skyBrightness;
                g += skyG * skyBrightness;
                bl += skyB * skyBrightness;
                float p = 2.0F * blockLevel - 1.0F;
                float mix = 0.9F * (p * p);
                r += Mth.lerp(mix, tintR, 1.0F) * blockBrightness;
                g += Mth.lerp(mix, tintG, 1.0F) * blockBrightness;
                bl += Mth.lerp(mix, tintB, 1.0F) * blockBrightness;
                r = Mth.lerp(bossDarkening, r, r * 0.7F);
                g = Mth.lerp(bossDarkening, g, g * 0.6F);
                bl = Mth.lerp(bossDarkening, bl, bl * 0.6F);
                r = Mth.clamp(r - darknessScale, 0.0F, 1.0F);
                g = Mth.clamp(g - darknessScale, 0.0F, 1.0F);
                bl = Mth.clamp(bl - darknessScale, 0.0F, 1.0F);
                float max = Math.max(Math.max(r, g), bl);
                float scale = 0.0F;
                if (max > 0.0F) {
                    float inv = 1.0F - max;
                    scale = (1.0F - inv * inv * inv * inv) / max;
                }
                r = Mth.lerp(brightness, r, r * scale);
                g = Mth.lerp(brightness, g, g * scale);
                bl = Mth.lerp(brightness, bl, bl * scale);
                int ir = vbp$unorm8(r);
                int ig = vbp$unorm8(g);
                int ib = vbp$unorm8(bl);
                this.lightPixels.setPixelRGBA(b, s, 0xFF000000 | ib << 16 | ig << 8 | ir);
            }
        }

        this.lightTexture.upload();
        this.minecraft.getProfiler().pop();
        ci.cancel();
    }

    @Unique
    private static float vbp$brightness(float level) {
        return level / (4.0F - 3.0F * level);
    }

    @Unique
    private static int vbp$unorm8(float value) {
        return Mth.clamp((int) (Mth.clamp(value, 0.0F, 1.0F) * 255.0F + 0.5F), 0, 255);
    }

    @org.spongepowered.asm.mixin.Unique
    private static int vbp$attr(ClientLevel level, com.coolfreeze23.vbparity.sweep.env.EnvAttribute<Integer> attribute, float partialTicks, int fallback) {
        Integer value = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, attribute, partialTicks);
        return value != null ? value : fallback;
    }
}
