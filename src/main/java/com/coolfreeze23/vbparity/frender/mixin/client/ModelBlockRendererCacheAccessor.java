package com.coolfreeze23.vbparity.frender.mixin.client;

import net.minecraft.client.renderer.block.ModelBlockRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** ModelBlockRenderer.CACHE: the per-thread light and shade cache the smooth-lighting code reads through. */
@Mixin(ModelBlockRenderer.class)
public interface ModelBlockRendererCacheAccessor {
    @Accessor("CACHE")
    static ThreadLocal<?> vbp$cache() {
        throw new AssertionError();
    }
}
