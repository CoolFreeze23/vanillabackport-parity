package com.coolfreeze23.vbparity.vhand.mixin.client;

import com.coolfreeze23.vbparity.vhand.NativeHand;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native AvatarRenderer.renderHand: the first-person arm is drawn in its rest pose (offset (-5|5, 2, 0), rotation
 * (0, 0, 0.1|-0.1)), whatever the third-person arm poses would be. 1.21.1 runs the full setupAnim first and only zeroes
 * xRot, so the yRot of a two-handed pose (a charged crossbow or a spyglass in the other hand, held spears...) leaks into
 * the empty hand. The sleeve follows the arm (it is the arm's child natively).
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererHandMixin extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    protected PlayerRendererHandMixin(EntityRendererProvider.Context context, PlayerModel<AbstractClientPlayer> model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "renderHand",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V",
            ordinal = 0))
    private void vbp$restPose(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player, ModelPart arm, ModelPart sleeve,
                              CallbackInfo ci) {
        if (!NativeHand.on()) {
            return;
        }
        boolean right = arm == this.getModel().rightArm;
        arm.x = right ? -5.0F : 5.0F;
        arm.y = 2.0F;
        arm.z = 0.0F;
        arm.xRot = 0.0F;
        arm.yRot = 0.0F;
        arm.zRot = right ? 0.1F : -0.1F;
        arm.xScale = 1.0F;
        arm.yScale = 1.0F;
        arm.zScale = 1.0F;
        sleeve.copyFrom(arm);
        sleeve.xScale = 1.0F;
        sleeve.yScale = 1.0F;
        sleeve.zScale = 1.0F;
    }
}
