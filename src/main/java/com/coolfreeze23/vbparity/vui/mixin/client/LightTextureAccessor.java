package com.coolfreeze23.vbparity.vui.mixin.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LightTexture.class)
public interface LightTextureAccessor {
    @Accessor("lightTextureLocation")
    ResourceLocation vbp$lightTextureLocation();
}
