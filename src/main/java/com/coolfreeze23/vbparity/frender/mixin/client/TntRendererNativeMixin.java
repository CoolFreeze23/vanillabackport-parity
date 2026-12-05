package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeTnt;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-08: primed TNT flashes white on the native smooth fuse ({@code (int)((fuse - partialTicks + 1) / 5) % 2 == 0}). */
@Mixin(TntRenderer.class)
public abstract class TntRendererNativeMixin {
    @WrapOperation(
        method = "render(Lnet/minecraft/world/entity/item/PrimedTnt;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/TntMinecartRenderer;renderWhiteSolidBlock(Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;Lnet/minecraft/world/level/block/state/BlockState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IZ)V")
    )
    private void vbp$nativeFlash(BlockRenderDispatcher dispatcher, BlockState state, PoseStack poseStack, MultiBufferSource buffer, int light, boolean white,
                                 Operation<Void> original, @Local(argsOnly = true) PrimedTnt entity, @Local(argsOnly = true, ordinal = 1) float partialTicks) {
        boolean lit = FRender.tntRender() ? NativeTnt.isLit(NativeTnt.fuse(entity.getFuse(), partialTicks)) : white;
        original.call(dispatcher, state, poseStack, buffer, light, lit);
    }
}
