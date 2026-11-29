package com.coolfreeze23.vbparity.systems.entity.client;

import com.coolfreeze23.vbparity.systems.entity.Mannequin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ArrowLayer;
import net.minecraft.client.renderer.entity.layers.BeeStingerLayer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;

/**
 * Client renderer for the mannequin, after native {@code AvatarRenderer}: the player model (wide or slim, by the profile's
 * skin), the profile's skin, armour, held items, head item, elytra, arrows and stingers, the hidden skin layers, the
 * swimming / gliding rotations, and the description line below the name (within 10 blocks, as native's
 * {@code below_name_distance} default). Untested in a client.
 */
public class MannequinRenderer extends EntityRenderer<Mannequin> {
    private final Model wide;
    private final Model slim;

    public MannequinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.wide = new Model(context, false);
        this.slim = new Model(context, true);
    }

    static PlayerSkin skin(Mannequin mannequin) {
        return Minecraft.getInstance().getSkinManager().getInsecureSkin(mannequin.getProfile().gameProfile());
    }

    private Model model(Mannequin mannequin) {
        return skin(mannequin).model() == PlayerSkin.Model.SLIM ? this.slim : this.wide;
    }

    @Override
    public void render(Mannequin entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        this.model(entity).render(entity, yaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Mannequin entity) {
        return skin(entity).texture();
    }

    static final class Model extends LivingEntityRenderer<Mannequin, PlayerModel<Mannequin>> {
        private boolean nameRendered;

        Model(EntityRendererProvider.Context context, boolean slim) {
            super(context, new PlayerModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), 0.5F);
            this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
            this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
            this.addLayer(new ArrowLayer<>(context, this));
            this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
            this.addLayer(new ElytraLayer<>(this, context.getModelSet()));
            this.addLayer(new BeeStingerLayer<>(this));
            this.addLayer(new com.coolfreeze23.vbparity.vclient.client.MannequinCapeLayer(this));
        }

        @Override
        public void render(Mannequin entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
            PlayerModel<Mannequin> m = this.getModel();
            m.setAllVisible(true);
            m.hat.visible = entity.isModelPartShown(PlayerModelPart.HAT);
            m.jacket.visible = entity.isModelPartShown(PlayerModelPart.JACKET);
            m.leftPants.visible = entity.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
            m.rightPants.visible = entity.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
            m.leftSleeve.visible = entity.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
            m.rightSleeve.visible = entity.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
            m.crouching = entity.isCrouching();
            HumanoidModel.ArmPose main = armPose(entity.getMainHandItem());
            HumanoidModel.ArmPose off = armPose(entity.getOffhandItem());
            if (entity.getMainArm() == HumanoidArm.RIGHT) {
                m.rightArmPose = main;
                m.leftArmPose = off;
            } else {
                m.rightArmPose = off;
                m.leftArmPose = main;
            }
            this.nameRendered = false;
            super.render(entity, yaw, partialTicks, poseStack, buffer, light);
            Component description = entity.getDescription();
            if (!this.nameRendered && description != null && this.entityRenderDispatcher.distanceToSqr(entity) < 100.0) {
                super.renderNameTag(entity, description, poseStack, buffer, light, partialTicks);
            }
        }

        private static HumanoidModel.ArmPose armPose(ItemStack stack) {
            return stack.isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        }

        @Override
        protected void renderNameTag(Mannequin entity, Component name, PoseStack poseStack, MultiBufferSource buffer, int light, float partialTicks) {
            this.nameRendered = true;
            poseStack.pushPose();
            Component description = entity.getDescription();
            if (description != null && this.entityRenderDispatcher.distanceToSqr(entity) < 100.0) {
                super.renderNameTag(entity, description, poseStack, buffer, light, partialTicks);
                poseStack.translate(0.0F, 9.0F * 1.15F * 0.025F, 0.0F);
            }
            super.renderNameTag(entity, name, poseStack, buffer, light, partialTicks);
            poseStack.popPose();
        }

        @Override
        protected boolean shouldShowName(Mannequin entity) {
            return super.shouldShowName(entity) && (entity.shouldShowName() || entity.hasCustomName() && entity == this.entityRenderDispatcher.crosshairPickEntity);
        }

        @Override
        protected void scale(Mannequin entity, PoseStack poseStack, float partialTicks) {
            poseStack.scale(0.9375F, 0.9375F, 0.9375F);
        }

        @Override
        protected void setupRotations(Mannequin entity, PoseStack poseStack, float bob, float yBodyRot, float partialTicks, float scale) {
            float swim = entity.getSwimAmount(partialTicks);
            float xRot = entity.getViewXRot(partialTicks);
            if (entity.isFallFlying()) {
                super.setupRotations(entity, poseStack, bob, yBodyRot, partialTicks, scale);
                float f = entity.getFallFlyingTicks() + partialTicks;
                float g = Mth.clamp(f * f / 100.0F, 0.0F, 1.0F);
                if (!entity.isAutoSpinAttack()) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(g * (-90.0F - xRot)));
                }
            } else if (swim > 0.0F || entity.getPose() == Pose.SWIMMING) {
                super.setupRotations(entity, poseStack, bob, yBodyRot, partialTicks, scale);
                float amount = entity.getPose() == Pose.SWIMMING && swim <= 0.0F ? 1.0F : swim;
                float target = entity.isInWater() ? -90.0F - xRot : -90.0F;
                poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(amount, 0.0F, target)));
                if (entity.isVisuallySwimming()) {
                    poseStack.translate(0.0F, -1.0F, 0.3F);
                }
            } else {
                super.setupRotations(entity, poseStack, bob, yBodyRot, partialTicks, scale);
            }
        }

        @Override
        public ResourceLocation getTextureLocation(Mannequin entity) {
            return skin(entity).texture();
        }
    }
}
