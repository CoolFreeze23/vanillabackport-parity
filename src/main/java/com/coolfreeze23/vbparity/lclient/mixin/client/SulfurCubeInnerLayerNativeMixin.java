package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.blackgear.vanillabackport.client.level.layer.SulfurCubeInnerLayer;
import com.coolfreeze23.vbparity.lclient.LClient;
import com.coolfreeze23.vbparity.lclient.client.NativeSulfurCube;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native 26.2 SulfurCubeInnerLayer render types (switch native_mob_models):
 * <ul>
 * <li>the inner core is drawn with entityTranslucent, so the transparent pixels of the inner texture stay transparent;
 * VB used entitySolid, which draws them opaque;</li>
 * <li>a swallowed block is drawn like a block item: the translucent item sheet when its model has translucent quads
 * (glass, ice, slime, honey) and the cutout block sheet with back-face culling otherwise; VB drew every block with the
 * no-cull cutout entity type, so translucent blocks came out cut out and inner faces showed.</li>
 * </ul>
 */
@Mixin(SulfurCubeInnerLayer.class)
public abstract class SulfurCubeInnerLayerNativeMixin {
    @WrapOperation(
        method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/blackgear/vanillabackport/common/level/entities/mob/monster/sulfur_cube/SulfurCube;FFFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;entitySolid(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;")
    )
    private RenderType vbp$translucentCore(ResourceLocation texture, Operation<RenderType> original) {
        return LClient.mobModels() ? RenderType.entityTranslucent(texture) : original.call(texture);
    }

    @WrapOperation(
        method = "renderSingleBlock",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;entityCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;")
    )
    private RenderType vbp$blockItemSheet(ResourceLocation atlas, Operation<RenderType> original, @Local(argsOnly = true) BlockState state) {
        return LClient.mobModels() ? NativeSulfurCube.blockRenderType(state) : original.call(atlas);
    }
}
