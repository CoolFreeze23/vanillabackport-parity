package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeStuckItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.BeeStingerLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.StuckInBodyLayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-RENDER-10: native placement of arrows and bee stingers stuck in players, and the native stinger model. */
@Mixin(StuckInBodyLayer.class)
public abstract class StuckInBodyLayerNativeMixin {
    @Shadow
    protected abstract int numStuck(LivingEntity entity);

    @Shadow
    protected abstract void renderStuckItem(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Entity entity, float x, float y, float z,
                                            float partialTick);

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$nativeStuck(PoseStack poseStack, MultiBufferSource buffer, int light, LivingEntity entity, float limbSwing, float limbSwingAmount,
                                 float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!FRender.stuckItems()) {
            return;
        }
        ci.cancel();
        int count = this.numStuck(entity);
        if (count <= 0) {
            return;
        }
        PlayerModel<?> model = (PlayerModel<?>) ((RenderLayer<?, ?>) (Object) this).getParentModel();
        boolean stinger = (Object) this instanceof BeeStingerLayer<?, ?>;
        RandomSource random = new SingleThreadedRandomSource(entity.getId());
        for (int i = 0; i < count; i++) {
            poseStack.pushPose();
            float[] dir = NativeStuckItems.place(poseStack, model, random, stinger);
            if (stinger) {
                NativeStuckItems.renderStinger(poseStack, buffer, light, dir[0], dir[1], dir[2]);
            } else {
                this.renderStuckItem(poseStack, buffer, light, entity, dir[0], dir[1], dir[2], partialTicks);
            }
            poseStack.popPose();
        }
    }
}
