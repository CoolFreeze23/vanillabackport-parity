package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native CapeLayer + PlayerCapeModel: the cape is a child of the body, so it follows the body's sneak tilt (0.5 rad and
 * the 3.2 px drop) and attack twist, instead of 1.21.1's fixed +25 degrees and the cloak shifts of PlayerModel.setupAnim;
 * a chestplate (an armor item in the chest slot) moves the cape by (0, -0.053125, 0.06875) blocks before the body
 * transform, and the forward lean fades out while fall flying.
 */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    protected CapeLayerMixin(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void vbp$nativeCape(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                                float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!AdultModels.on()) {
            return;
        }
        ci.cancel();
        if (player.isInvisible() || !player.isModelPartShown(PlayerModelPart.CAPE)) {
            return;
        }
        PlayerSkin skin = player.getSkin();
        if (skin.capeTexture() == null) {
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(Items.ELYTRA)) {
            return;
        }
        double dx = Mth.lerp((double) partialTicks, player.xCloakO, player.xCloak) - Mth.lerp((double) partialTicks, player.xo, player.getX());
        double dy = Mth.lerp((double) partialTicks, player.yCloakO, player.yCloak) - Mth.lerp((double) partialTicks, player.yo, player.getY());
        double dz = Mth.lerp((double) partialTicks, player.zCloakO, player.zCloak) - Mth.lerp((double) partialTicks, player.zo, player.getZ());
        float bodyRot = Mth.rotLerp(partialTicks, player.yBodyRotO, player.yBodyRot);
        double forwardX = Mth.sin(bodyRot * (float) (Math.PI / 180.0));
        double forwardZ = -Mth.cos(bodyRot * (float) (Math.PI / 180.0));
        float flap = Mth.clamp((float) dy * 10.0F, -6.0F, 32.0F);
        float fallFlying = player.getFallFlyingTicks() + partialTicks;
        float lean = (float) (dx * forwardX + dz * forwardZ) * 100.0F;
        lean *= 1.0F - Mth.clamp(fallFlying * fallFlying / 100.0F, 0.0F, 1.0F);
        lean = Mth.clamp(lean, 0.0F, 150.0F);
        float lean2 = Mth.clamp((float) (dx * forwardZ - dz * forwardX) * 100.0F, -20.0F, 20.0F);
        // native ClientAvatarState: only LocalPlayer.move adds walk distance (other players keep 0, so no walk flap);
        // the local player's walk distance and bob are the native ones tracked by vhand's ViewBob
        if (player instanceof com.coolfreeze23.vbparity.vhand.ViewBob state) {
            float bob = Mth.lerp(partialTicks, state.vbp$bobO(), state.vbp$bob());
            flap += Mth.sin(Mth.lerp(partialTicks, state.vbp$walkDistO(), state.vbp$walkDist()) * 6.0F) * 32.0F * bob;
        }
        poseStack.pushPose();
        if (chest.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == EquipmentSlot.CHEST) {
            poseStack.translate(0.0F, -0.053125F, 0.06875F);
        }
        PlayerModel<AbstractClientPlayer> model = this.getParentModel();
        model.body.translateAndRotate(poseStack);
        poseStack.translate(0.0F, 0.0F, 0.125F);
        poseStack.mulPose(Axis.XP.rotationDegrees(6.0F + lean / 2.0F + flap));
        poseStack.mulPose(Axis.ZP.rotationDegrees(lean2 / 2.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - lean2 / 2.0F));
        ModelPart cloak = ((PlayerModelAccessor) model).vbp$cloak();
        float x = cloak.x, y = cloak.y, z = cloak.z, xr = cloak.xRot, yr = cloak.yRot, zr = cloak.zRot;
        cloak.setPos(0.0F, 0.0F, 0.0F);
        cloak.setRotation(0.0F, 0.0F, 0.0F);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entitySolid(skin.capeTexture()));
        model.renderCloak(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        cloak.setPos(x, y, z);
        cloak.setRotation(xr, yr, zr);
        poseStack.popPose();
    }
}
