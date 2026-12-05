package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeTnt;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-RENDER-08: a lit TNT minecart's block swells around its centre ({@code translate(-swell / 2, 0, -swell / 2)} before
 * the scale, native TntMinecartRenderer.submitMinecartContents) and flashes on the native smooth fuse.
 */
@Mixin(TntMinecartRenderer.class)
public abstract class TntMinecartRendererNativeMixin {
    private static final String CONTENTS =
        "renderMinecartContents(Lnet/minecraft/world/entity/vehicle/MinecartTNT;FLnet/minecraft/world/level/block/state/BlockState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @Inject(method = CONTENTS, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private void vbp$centreSwell(MinecartTNT entity, float partialTicks, BlockState state, PoseStack poseStack, MultiBufferSource buffer, int light,
                                 CallbackInfo ci) {
        if (FRender.tntRender()) {
            float swell = NativeTnt.swellAmount(NativeTnt.fuse(entity.getFuse(), partialTicks));
            poseStack.translate(-swell * 0.5, 0.0, -swell * 0.5);
        }
    }

    @WrapOperation(
        method = CONTENTS,
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/TntMinecartRenderer;renderWhiteSolidBlock(Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;Lnet/minecraft/world/level/block/state/BlockState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IZ)V")
    )
    private void vbp$nativeFlash(BlockRenderDispatcher dispatcher, BlockState state, PoseStack poseStack, MultiBufferSource buffer, int light, boolean white,
                                 Operation<Void> original, @Local(argsOnly = true) MinecartTNT entity, @Local(argsOnly = true) float partialTicks) {
        boolean lit = white;
        if (FRender.tntRender()) {
            int fuse = entity.getFuse();
            lit = fuse > -1 && NativeTnt.isLit(NativeTnt.fuse(fuse, partialTicks));
        }
        original.call(dispatcher, state, poseStack, buffer, light, lit);
    }
}
