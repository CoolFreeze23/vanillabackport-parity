package com.coolfreeze23.vbparity.animals.water.mixin.client;

import com.coolfreeze23.vbparity.animals.water.WaterBaby;
import com.coolfreeze23.vbparity.animals.water.client.WaterBabyClient;
import com.coolfreeze23.vbparity.animals.water.client.model.BabyDolphinModel;
import com.coolfreeze23.vbparity.animals.water.client.model.BabySquidModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DolphinRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.SquidRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PAS-GW-04: native {@code AgeableMobRenderer} picks the baby model for baby squid, glow squid and dolphins. The baby
 * model is swapped in for one {@code render} call (as the variants baby models are).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererWaterBabyMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow
    protected M model;
    @Unique
    private EntityModel<?> vbp$waterBabyModel;
    @Unique
    private M vbp$waterAdultModel;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$createWaterBaby(EntityRendererProvider.Context context, M model, float shadowRadius, CallbackInfo ci) {
        Object self = this;
        if (self instanceof SquidRenderer<?>) {
            this.vbp$waterBabyModel = new BabySquidModel<>(context.bakeLayer(WaterBabyClient.SQUID_BABY));
        } else if (self instanceof DolphinRenderer) {
            this.vbp$waterBabyModel = new BabyDolphinModel<>(context.bakeLayer(WaterBabyClient.DOLPHIN_BABY));
        }
    }

    @SuppressWarnings("unchecked")
    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("HEAD")
    )
    private void vbp$swapInWaterBaby(T entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light, CallbackInfo ci) {
        if (this.vbp$waterBabyModel != null && this.vbp$waterAdultModel == null && WaterBaby.canBeABaby(entity) && entity.isBaby()) {
            this.vbp$waterAdultModel = this.model;
            this.model = (M) this.vbp$waterBabyModel;
        }
    }

    @Inject(
        method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("RETURN")
    )
    private void vbp$swapOutWaterBaby(T entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light, CallbackInfo ci) {
        if (this.vbp$waterAdultModel != null) {
            this.model = this.vbp$waterAdultModel;
            this.vbp$waterAdultModel = null;
        }
    }
}
