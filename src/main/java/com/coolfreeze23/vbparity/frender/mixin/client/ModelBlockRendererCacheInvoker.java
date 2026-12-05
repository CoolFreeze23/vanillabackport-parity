package com.coolfreeze23.vbparity.frender.mixin.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** ModelBlockRenderer.Cache lookups (package-private class). */
@Mixin(targets = "net.minecraft.client.renderer.block.ModelBlockRenderer$Cache")
public interface ModelBlockRendererCacheInvoker {
    @Invoker("getLightColor")
    int vbp$lightColor(BlockState state, BlockAndTintGetter level, BlockPos pos);

    @Invoker("getShadeBrightness")
    float vbp$shadeBrightness(BlockState state, BlockAndTintGetter level, BlockPos pos);
}
