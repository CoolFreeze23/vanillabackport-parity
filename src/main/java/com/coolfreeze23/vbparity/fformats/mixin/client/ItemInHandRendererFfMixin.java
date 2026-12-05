package com.coolfreeze23.vbparity.fformats.mixin.client;

import com.coolfreeze23.vbparity.fformats.client.FfItemModels;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-RENDER-14: the item definition properties of the first-person hand: {@code hand_animation_on_swap: false} swaps
 * the held item without the lower-and-raise animation, {@code swap_animation_scale} scales it.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererFfMixin {
    @WrapOperation(method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean vbp$noSwapAnimation(ItemStack visible, ItemStack expected, Operation<Boolean> original) {
        return original.call(visible, expected) || !FfItemModels.handAnimationOnSwap(expected);
    }

    @WrapOperation(method = "renderHandsWithItems",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void vbp$swapAnimationScale(ItemInHandRenderer renderer, AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand,
                                        float swingProgress, ItemStack stack, float equippedProgress, PoseStack pose, MultiBufferSource buffers,
                                        int light, Operation<Void> original) {
        original.call(renderer, player, partialTicks, pitch, hand, swingProgress, stack, FfItemModels.swapAnimationScale(stack) * equippedProgress,
            pose, buffers, light);
    }
}
