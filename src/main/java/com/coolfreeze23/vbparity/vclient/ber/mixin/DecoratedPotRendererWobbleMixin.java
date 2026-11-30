package com.coolfreeze23.vbparity.vclient.ber.mixin;

import com.coolfreeze23.vbparity.vclient.ber.NativeBer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.blockentity.DecoratedPotRenderer;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native DecoratedPotRenderer.submit tests {@code state.wobbleStyle == POSITIVE}, but extractRenderState never fills
 * {@code wobbleStyle} (always null), so every wobble plays the NEGATIVE animation (a decaying turn about Y), timed with
 * the duration of the real style (POSITIVE 7 ticks, NEGATIVE 10). Here the POSITIVE comparison never matches.
 */
@Mixin(DecoratedPotRenderer.class)
public abstract class DecoratedPotRendererWobbleMixin {
    @ModifyExpressionValue(
        method = "render(Lnet/minecraft/world/level/block/entity/DecoratedPotBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/world/level/block/entity/DecoratedPotBlockEntity$WobbleStyle;POSITIVE:Lnet/minecraft/world/level/block/entity/DecoratedPotBlockEntity$WobbleStyle;"
        )
    )
    private DecoratedPotBlockEntity.WobbleStyle vbparity$nativeWobble(DecoratedPotBlockEntity.WobbleStyle positive) {
        return NativeBer.on() ? null : positive;
    }
}
