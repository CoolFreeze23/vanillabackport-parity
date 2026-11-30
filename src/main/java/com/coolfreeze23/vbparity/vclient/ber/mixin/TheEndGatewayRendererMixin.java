package com.coolfreeze23.vbparity.vclient.ber.mixin;

import com.coolfreeze23.vbparity.vclient.ber.NativeBer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.blockentity.TheEndGatewayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native TheEndGatewayRenderer: a spawning gateway's beam height is sin(progress * pi) * level.getMaxY() (26.x: the
 * highest block), one less than 1.21.1's getMaxBuildHeight() (the exclusive top).
 */
@Mixin(TheEndGatewayRenderer.class)
public abstract class TheEndGatewayRendererMixin {
    @ModifyExpressionValue(
        method = "render(Lnet/minecraft/world/level/block/entity/TheEndGatewayBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getMaxBuildHeight()I")
    )
    private int vbparity$maxY(int maxBuildHeight) {
        return NativeBer.on() ? maxBuildHeight - 1 : maxBuildHeight;
    }
}
