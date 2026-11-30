package com.coolfreeze23.vbparity.vui.mixin.client.access;

import com.mojang.blaze3d.audio.SoundBuffer;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundBufferLibrary.class)
public interface SoundBufferLibraryAccessor {
    @Accessor("cache")
    Map<ResourceLocation, CompletableFuture<SoundBuffer>> vbp$cache();
}
