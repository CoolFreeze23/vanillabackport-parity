package com.coolfreeze23.vbparity.vbabiesa.mixin.client;

import com.coolfreeze23.vbparity.vbabiesa.NativeBabiesA;
import com.coolfreeze23.vbparity.vbabiesa.model.BabyLlamaModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.LlamaDecorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.animal.horse.Llama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-11: native LlamaDecorLayer for a baby: no carpet ({@code !state.isBaby}); a trader llama baby wears the
 * {@code trader_llama_baby} equipment texture on the baby decor mesh (llama_baby#decor, deformation 0.2), drawn like
 * every equipment layer with {@code armorCutoutNoCull}, no overlay and no tint.
 */
@Mixin(LlamaDecorLayer.class)
public abstract class LlamaDecorLayerBabyMixin {
    @Unique
    private BabyLlamaModel vbp$babyDecor;

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/horse/Llama;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$babyDecor(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Llama llama, float limbSwing, float limbSwingAmount,
                               float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!NativeBabiesA.on(llama)) {
            return;
        }
        ci.cancel();
        if (!llama.isTraderLlama()) {
            return;
        }
        if (this.vbp$babyDecor == null) {
            this.vbp$babyDecor = new BabyLlamaModel(Minecraft.getInstance().getEntityModels().bakeLayer(NativeBabiesA.LLAMA_DECOR));
        }
        this.vbp$babyDecor.prepareMobModel(llama, limbSwing, limbSwingAmount, partialTicks);
        this.vbp$babyDecor.setupAnim(llama, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        this.vbp$babyDecor.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(NativeBabiesA.TRADER_LLAMA_BABY_DECOR)),
            packedLight, OverlayTexture.NO_OVERLAY);
    }
}
