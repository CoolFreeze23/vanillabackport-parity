package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.ChunkFade;
import com.coolfreeze23.vbparity.vui.NativeTextureFiltering;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-13 chunk fade-in and CL-18 texture filtering in the 1.21.1 chunk renderer: fade durations are given to the
 * sections compiled in compileSections (native LevelRenderer.compileSections), each section's visibility goes to the
 * ChunkVisibility uniform before it is drawn, and faded-out sections hide their entities and block entities like
 * native isSectionCompiledAndVisible / LevelExtractor (visibility below 0.3).
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererChunkFadeMixin {
    @Shadow
    private ViewArea viewArea;

    @Unique
    private BlockPos vbp$compileCamera = BlockPos.ZERO;
    @Unique
    private long vbp$fadeDuration;

    @Inject(method = "compileSections", at = @At("HEAD"))
    private void vbp$compileStart(Camera camera, CallbackInfo ci) {
        this.vbp$compileCamera = camera.getBlockPosition();
        this.vbp$fadeDuration = ChunkFade.fadeDurationMillis();
    }

    @Unique
    private void vbp$assignFade(SectionRenderDispatcher.RenderSection section) {
        BlockPos center = section.getOrigin().offset(8, 8, 8);
        boolean nearby = center.distSqr(this.vbp$compileCamera) < 768.0;
        ((ChunkFade.Section) section).vbp$setFadeDuration(nearby ? 0L : this.vbp$fadeDuration);
    }

    @WrapOperation(method = "compileSections", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;rebuildSectionSync(Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;Lnet/minecraft/client/renderer/chunk/RenderRegionCache;)V"))
    private void vbp$fadeSync(SectionRenderDispatcher dispatcher, SectionRenderDispatcher.RenderSection section, RenderRegionCache cache,
                              Operation<Void> original) {
        this.vbp$assignFade(section);
        original.call(dispatcher, section, cache);
    }

    @WrapOperation(method = "compileSections", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;rebuildSectionAsync(Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;Lnet/minecraft/client/renderer/chunk/RenderRegionCache;)V"))
    private void vbp$fadeAsync(SectionRenderDispatcher.RenderSection section, SectionRenderDispatcher dispatcher, RenderRegionCache cache,
                               Operation<Void> original) {
        this.vbp$assignFade(section);
        original.call(section, dispatcher, cache);
    }

    @Inject(method = "renderSectionLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderInstance;apply()V", shift = At.Shift.AFTER))
    private void vbp$layerStart(RenderType renderType, double x, double y, double z, Matrix4f frustum, Matrix4f projection, CallbackInfo ci) {
        NativeTextureFiltering.begin(RenderSystem.getShader());
    }

    @WrapOperation(method = "renderSectionLayer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexBuffer;"))
    private VertexBuffer vbp$sectionVisibility(SectionRenderDispatcher.RenderSection section, RenderType renderType, Operation<VertexBuffer> original) {
        ShaderInstance shader = RenderSystem.getShader();
        if (shader != null && ChunkFade.on()) {
            var uniform = shader.getUniform("ChunkVisibility");
            if (uniform != null) {
                uniform.set(((ChunkFade.Section) section).vbp$visibility());
                uniform.upload();
            }
        }
        return original.call(section, renderType);
    }

    @Inject(method = "renderSectionLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderInstance;clear()V"))
    private void vbp$layerEnd(RenderType renderType, double x, double y, double z, Matrix4f frustum, Matrix4f projection, CallbackInfo ci) {
        ShaderInstance shader = RenderSystem.getShader();
        if (shader != null) {
            var uniform = shader.getUniform("ChunkVisibility");
            if (uniform != null) {
                uniform.set(1.0F);
                uniform.upload();
            }
        }
        NativeTextureFiltering.end(shader);
    }

    @ModifyReturnValue(method = "isSectionCompiled", at = @At("RETURN"))
    private boolean vbp$visibleEnough(boolean compiled, BlockPos pos) {
        if (!compiled || !ChunkFade.on()) {
            return compiled;
        }
        SectionRenderDispatcher.RenderSection section = this.viewArea.getRenderSectionAt(pos);
        return section == null || ((ChunkFade.Section) section).vbp$visibility() >= 0.3F;
    }

    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;getCompiled()Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$CompiledSection;"))
    private SectionRenderDispatcher.CompiledSection vbp$hideFadingBlockEntities(SectionRenderDispatcher.RenderSection section,
                                                                                 Operation<SectionRenderDispatcher.CompiledSection> original) {
        if (ChunkFade.on() && ((ChunkFade.Section) section).vbp$visibility() < 0.3F) {
            return SectionRenderDispatcher.CompiledSection.EMPTY;
        }
        return original.call(section);
    }
}
