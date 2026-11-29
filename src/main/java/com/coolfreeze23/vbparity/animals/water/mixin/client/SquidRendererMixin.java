package com.coolfreeze23.vbparity.animals.water.mixin.client;

import com.coolfreeze23.vbparity.animals.water.client.WaterBabyClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.SquidRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Squid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-GW-04: native SquidRenderer baby texture and baby pivot ({@code isBaby ? 0.25 : 0.5}, {@code isBaby ? -0.6 : -1.2}). */
@Mixin(SquidRenderer.class)
public abstract class SquidRendererMixin {
    @Unique
    private boolean vbp$renderingBaby;

    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Squid;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void vbp$babyTexture(Squid entity, CallbackInfoReturnable<ResourceLocation> cir) {
        if (entity.isBaby()) {
            cir.setReturnValue(WaterBabyClient.SQUID_BABY_TEXTURE);
        }
    }

    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/animal/Squid;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("HEAD"))
    private void vbp$markBaby(Squid entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale, CallbackInfo ci) {
        this.vbp$renderingBaby = entity.isBaby();
    }

    @ModifyArg(method = "setupRotations(Lnet/minecraft/world/entity/animal/Squid;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 0), index = 1)
    private float vbp$babyPivotUp(float y) {
        return this.vbp$renderingBaby ? 0.25F : y;
    }

    @ModifyArg(method = "setupRotations(Lnet/minecraft/world/entity/animal/Squid;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 1), index = 1)
    private float vbp$babyPivotDown(float y) {
        return this.vbp$renderingBaby ? -0.6F : y;
    }
}
