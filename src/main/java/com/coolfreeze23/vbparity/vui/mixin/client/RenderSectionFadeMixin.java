package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.ChunkFade;
import net.minecraft.Util;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native RenderSection.uploadedTime / fadeDuration: set on the first mesh after a reset, cleared by reset. */
@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class RenderSectionFadeMixin implements ChunkFade.Section {
    @Unique
    private volatile long vbp$uploadedTime;
    @Unique
    private volatile long vbp$fadeDuration;

    @Override
    public long vbp$uploadedTime() {
        return this.vbp$uploadedTime;
    }

    @Override
    public long vbp$fadeDuration() {
        return this.vbp$fadeDuration;
    }

    @Override
    public void vbp$setFadeDuration(long millis) {
        this.vbp$fadeDuration = millis;
    }

    @Inject(method = "setCompiled", at = @At("HEAD"))
    private void vbp$firstUpload(SectionRenderDispatcher.CompiledSection compiled, CallbackInfo ci) {
        if (this.vbp$uploadedTime == 0L) {
            this.vbp$uploadedTime = Util.getMillis();
        }
    }

    @Inject(method = "reset", at = @At("TAIL"))
    private void vbp$reset(CallbackInfo ci) {
        this.vbp$uploadedTime = 0L;
    }
}
