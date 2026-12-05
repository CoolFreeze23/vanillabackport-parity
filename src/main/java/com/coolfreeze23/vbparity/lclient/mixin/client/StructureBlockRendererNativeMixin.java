package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.LClient;
import com.coolfreeze23.vbparity.lclient.client.NativeStructureBox;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.StructureBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 structure block outline (BlockEntityWithBoundingBoxRenderer, switch native_block_entity_renderers):
 * <ul>
 * <li>the box is an AABB, so the three tinted edges always start at its minimum corner (1.21.1 started them at the
 * corner the rotation put first), and the tint is 0.9 grey times 0x77 (106/255) instead of 0.5;</li>
 * <li>the air / structure void / barrier / light markers fill the rotated and mirrored outline box (getRenderableBox);
 * 1.21.1 marked the unrotated box from the structure position.</li>
 * </ul>
 */
@Mixin(StructureBlockRenderer.class)
public abstract class StructureBlockRendererNativeMixin {
    @WrapOperation(
        method = "render(Lnet/minecraft/world/level/block/entity/StructureBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLineBox(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDDDDFFFFFFF)V")
    )
    private void vbp$nativeOutline(PoseStack pose, VertexConsumer consumer, double x0, double y0, double z0, double x1, double y1, double z1,
                                   float r, float g, float b, float a, float r2, float g2, float b2, Operation<Void> original) {
        if (!LClient.blockEntityRenderers()) {
            original.call(pose, consumer, x0, y0, z0, x1, y1, z1, r, g, b, a, r2, g2, b2);
            return;
        }
        float c = NativeStructureBox.CORNER;
        original.call(pose, consumer, Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1),
            r, g, b, a, c, c, c);
    }

    @Inject(method = "renderInvisibleBlocks", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeMarkers(StructureBlockEntity be, MultiBufferSource buffer, PoseStack pose, CallbackInfo ci) {
        if (!LClient.blockEntityRenderers() || be.getLevel() == null) {
            return;
        }
        ci.cancel();
        int[] box = NativeStructureBox.box(be);
        VertexConsumer consumer = buffer.getBuffer(RenderType.lines());
        BlockPos start = be.getBlockPos().offset(box[0], box[1], box[2]);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = 0; x < box[3]; x++) {
            for (int y = 0; y < box[4]; y++) {
                for (int z = 0; z < box[5]; z++) {
                    BlockState state = be.getLevel().getBlockState(at.setWithOffset(start, x, y, z));
                    boolean air = state.isAir();
                    boolean voidBlock = state.is(Blocks.STRUCTURE_VOID);
                    boolean barrier = state.is(Blocks.BARRIER);
                    boolean light = state.is(Blocks.LIGHT);
                    if (!air && !voidBlock && !barrier && !light) {
                        continue;
                    }
                    float grow = air ? 0.05F : 0.0F;
                    double rx0 = (float) (box[0] + x) + 0.45F - grow;
                    double ry0 = (float) (box[1] + y) + 0.45F - grow;
                    double rz0 = (float) (box[2] + z) + 0.45F - grow;
                    double rx1 = (float) (box[0] + x) + 0.55F + grow;
                    double ry1 = (float) (box[1] + y) + 0.55F + grow;
                    double rz1 = (float) (box[2] + z) + 0.55F + grow;
                    if (air) {
                        LevelRenderer.renderLineBox(pose, consumer, rx0, ry0, rz0, rx1, ry1, rz1, 0.5F, 0.5F, 1.0F, 1.0F);
                    } else if (voidBlock) {
                        LevelRenderer.renderLineBox(pose, consumer, rx0, ry0, rz0, rx1, ry1, rz1, 1.0F, 0.75F, 0.75F, 1.0F);
                    } else if (barrier) {
                        LevelRenderer.renderLineBox(pose, consumer, rx0, ry0, rz0, rx1, ry1, rz1, 1.0F, 0.0F, 0.0F, 1.0F);
                    } else {
                        LevelRenderer.renderLineBox(pose, consumer, rx0, ry0, rz0, rx1, ry1, rz1, 1.0F, 1.0F, 0.0F, 1.0F);
                    }
                }
            }
        }
    }
}
