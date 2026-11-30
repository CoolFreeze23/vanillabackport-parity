package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import com.coolfreeze23.vbparity.vui.VuiRenderTypes;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native LevelRenderer.submitBlockOutline with "High Contrast Block Outline": a 7 px black secondary outline where the
 * outline is hidden by geometry, then the outline in 0xFF57FFE1 instead of 40% black.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererHighContrastOutlineMixin {
    @Shadow private net.minecraft.client.multiplayer.ClientLevel level;

    @Shadow
    private static void renderShape(PoseStack poseStack, VertexConsumer consumer, VoxelShape shape, double x, double y, double z, float red, float green,
                                    float blue, float alpha) {
        throw new AssertionError();
    }

    @Inject(method = "renderHitOutline", at = @At("HEAD"), cancellable = true)
    private void vbp$highContrast(PoseStack poseStack, VertexConsumer consumer, Entity entity, double camX, double camY, double camZ, BlockPos pos,
                                  BlockState state, CallbackInfo ci) {
        if (!NativeOptions.on() || !NativeOptions.HIGH_CONTRAST_BLOCK_OUTLINE.get()) {
            return;
        }
        VoxelShape shape = state.getShape(this.level, pos, CollisionContext.of(entity));
        double x = pos.getX() - camX;
        double y = pos.getY() - camY;
        double z = pos.getZ() - camZ;
        BufferBuilder secondary = Tesselator.getInstance().begin(VuiRenderTypes.SECONDARY_BLOCK_OUTLINE.mode(), VuiRenderTypes.SECONDARY_BLOCK_OUTLINE.format());
        renderShape(poseStack, secondary, shape, x, y, z, 0.0F, 0.0F, 0.0F, 1.0F);
        MeshData mesh = secondary.build();
        if (mesh != null) {
            VuiRenderTypes.SECONDARY_BLOCK_OUTLINE.draw(mesh);
        }
        renderShape(poseStack, consumer, shape, x, y, z, 0x57 / 255.0F, 0xFF / 255.0F, 0xE1 / 255.0F, 1.0F);
        ci.cancel();
    }
}
