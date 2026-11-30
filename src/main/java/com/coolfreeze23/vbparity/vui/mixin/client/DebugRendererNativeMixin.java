package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.debug.DebugEntryList;
import com.coolfreeze23.vbparity.vui.debug.NativeDebugEntries;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native DebugRenderer.refreshRendererList: the debug renderers are switched by debug entries (Debug Options screen,
 * F3+B / F3+G). 1.21.1 ships the same visualisers but only behind compile-time flags; they draw here when their entry
 * is enabled. Hitboxes, chunk borders and the section path / visibility views take their 1.21.1 flags from the entries.
 */
@Mixin(DebugRenderer.class)
public abstract class DebugRendererNativeMixin {
    @Shadow private boolean renderChunkborder;
    @Shadow @Final public DebugRenderer.SimpleDebugRenderer waterDebugRenderer;
    @Shadow @Final public DebugRenderer.SimpleDebugRenderer heightMapRenderer;
    @Shadow @Final public DebugRenderer.SimpleDebugRenderer collisionBoxRenderer;
    @Shadow @Final public DebugRenderer.SimpleDebugRenderer supportBlockRenderer;
    @Shadow @Final public DebugRenderer.SimpleDebugRenderer lightDebugRenderer;
    @Shadow @Final public DebugRenderer.SimpleDebugRenderer solidFaceRenderer;
    @Shadow @Final public DebugRenderer.SimpleDebugRenderer chunkRenderer;

    @Inject(method = "render", at = @At("HEAD"))
    private void vbp$syncFlags(PoseStack poseStack, MultiBufferSource.BufferSource buffers, double camX, double camY, double camZ, CallbackInfo ci) {
        if (!DebugEntryList.on()) {
            return;
        }
        DebugEntryList entries = DebugEntryList.get();
        Minecraft mc = Minecraft.getInstance();
        this.renderChunkborder = entries.isCurrentlyEnabled(NativeDebugEntries.CHUNK_BORDERS);
        mc.getEntityRenderDispatcher().setRenderHitBoxes(entries.isCurrentlyEnabled(NativeDebugEntries.ENTITY_HITBOXES));
        mc.sectionPath = entries.isCurrentlyEnabled(NativeDebugEntries.CHUNK_SECTION_PATHS);
        mc.sectionVisibility = entries.isCurrentlyEnabled(NativeDebugEntries.CHUNK_SECTION_VISIBILITY);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$entryRenderers(PoseStack poseStack, MultiBufferSource.BufferSource buffers, double camX, double camY, double camZ,
                                    CallbackInfo ci) {
        if (!DebugEntryList.on()) {
            return;
        }
        DebugEntryList entries = DebugEntryList.get();
        this.vbp$draw(entries, NativeDebugEntries.VISUALIZE_WATER_LEVELS, this.waterDebugRenderer, poseStack, buffers, camX, camY, camZ);
        this.vbp$draw(entries, NativeDebugEntries.VISUALIZE_HEIGHTMAP, this.heightMapRenderer, poseStack, buffers, camX, camY, camZ);
        this.vbp$draw(entries, NativeDebugEntries.VISUALIZE_COLLISION_BOXES, this.collisionBoxRenderer, poseStack, buffers, camX, camY, camZ);
        this.vbp$draw(entries, NativeDebugEntries.VISUALIZE_ENTITY_SUPPORTING_BLOCKS, this.supportBlockRenderer, poseStack, buffers, camX, camY, camZ);
        if (entries.isCurrentlyEnabled(NativeDebugEntries.VISUALIZE_BLOCK_LIGHT_LEVELS) || entries.isCurrentlyEnabled(NativeDebugEntries.VISUALIZE_SKY_LIGHT_LEVELS)) {
            this.lightDebugRenderer.render(poseStack, buffers, camX, camY, camZ);
        }
        this.vbp$draw(entries, NativeDebugEntries.VISUALIZE_SOLID_FACES, this.solidFaceRenderer, poseStack, buffers, camX, camY, camZ);
        if (Minecraft.getInstance().getSingleplayerServer() != null) {
            this.vbp$draw(entries, NativeDebugEntries.VISUALIZE_CHUNKS_ON_SERVER, this.chunkRenderer, poseStack, buffers, camX, camY, camZ);
        }
        if (entries.isCurrentlyEnabled(NativeDebugEntries.VISUALIZE_SKY_LIGHT_SECTIONS)) {
            ((DebugRenderer) (Object) this).skyLightSectionDebugRenderer.render(poseStack, buffers, camX, camY, camZ);
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private void vbp$draw(DebugEntryList entries, ResourceLocation id, DebugRenderer.SimpleDebugRenderer renderer, PoseStack poseStack,
                          MultiBufferSource.BufferSource buffers, double camX, double camY, double camZ) {
        if (entries.isCurrentlyEnabled(id)) {
            renderer.render(poseStack, buffers, camX, camY, camZ);
        }
    }
}
