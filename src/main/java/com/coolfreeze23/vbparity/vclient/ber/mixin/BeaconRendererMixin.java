package com.coolfreeze23.vbparity.vclient.ber.mixin;

import com.coolfreeze23.vbparity.vclient.ber.NativeBer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native BeaconRenderer: the top beam section is 2048 blocks tall (1.21.1: 1024); past 96 blocks of horizontal distance
 * the beam radii grow by max(1, distance / 96) unless the player looks through a spyglass; the beam is drawn out to the
 * render distance (1.21.1: 256 blocks). The NeoForge render box is raised to cover the taller beam.
 */
@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererMixin {
    @Unique
    private static float vbparity$radiusScale = 1.0F;

    @Inject(
        method = "render(Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD")
    )
    private void vbparity$radius(BeaconBlockEntity beacon, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay,
                                 CallbackInfo ci) {
        float scale = 1.0F;
        if (NativeBer.on()) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || !player.isScoping()) {
                Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
                float distance = (float) camera.subtract(Vec3.atCenterOf(beacon.getBlockPos())).horizontalDistance();
                scale = Math.max(1.0F, distance / 96.0F);
            }
        }
        vbparity$radiusScale = scale;
    }

    @ModifyConstant(
        method = "render(Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        constant = @Constant(intValue = 1024)
    )
    private int vbparity$topSection(int height) {
        return NativeBer.on() ? 2048 : height;
    }

    @ModifyConstant(
        method = "renderBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;FJIII)V",
        constant = {@Constant(floatValue = 0.2F), @Constant(floatValue = 0.25F)}
    )
    private static float vbparity$scaleRadius(float radius) {
        return radius * vbparity$radiusScale;
    }

    @Inject(method = "getViewDistance", at = @At("HEAD"), cancellable = true)
    private void vbparity$viewDistance(CallbackInfoReturnable<Integer> cir) {
        if (NativeBer.on()) {
            cir.setReturnValue(Minecraft.getInstance().options.getEffectiveRenderDistance() * 16);
        }
    }

    @Inject(
        method = "getRenderBoundingBox(Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;)Lnet/minecraft/world/phys/AABB;",
        at = @At("RETURN"),
        cancellable = true,
        remap = false
    )
    private void vbparity$renderBox(BeaconBlockEntity beacon, CallbackInfoReturnable<AABB> cir) {
        if (NativeBer.on()) {
            AABB box = cir.getReturnValue();
            cir.setReturnValue(box.setMaxY(Math.max(box.maxY, beacon.getBlockPos().getY() + 4096.0)));
        }
    }
}
