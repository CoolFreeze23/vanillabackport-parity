package com.coolfreeze23.vbparity.vclient.client;

import com.coolfreeze23.vbparity.systems.entity.Mannequin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Native CapeLayer for the mannequin (AvatarRenderer: avatars, mannequins included, wear their profile's cape). The cape
 * physics are native ClientAvatarState (cloak position eased 0.25 per tick toward the entity, snapped beyond 10 blocks;
 * bob eased 0.4 toward min(0.1, horizontal speed) on the ground) and AvatarRenderer.extractCapeState (flap, lean, lean2
 * clamps). A chestplate moves the cape back like native (translate 0, -0.053125, 0.06875); elytra hide it.
 */
public class MannequinCapeLayer extends RenderLayer<Mannequin, PlayerModel<Mannequin>> {
    private static final Map<Mannequin, State> STATES = new WeakHashMap<>();

    public MannequinCapeLayer(RenderLayerParent<Mannequin, PlayerModel<Mannequin>> parent) {
        super(parent);
    }

    private static final class State {
        int lastTick = Integer.MIN_VALUE;
        double xCloak, yCloak, zCloak, xCloakO, yCloakO, zCloakO;
        float bob, bobO;
        boolean init;

        void tick(Mannequin e) {
            if (!this.init) {
                this.xCloak = this.xCloakO = e.getX();
                this.yCloak = this.yCloakO = e.getY();
                this.zCloak = this.zCloakO = e.getZ();
                this.init = true;
            }
            this.xCloakO = this.xCloak;
            this.yCloakO = this.yCloak;
            this.zCloakO = this.zCloak;
            double x = e.getX() - this.xCloak;
            double y = e.getY() - this.yCloak;
            double z = e.getZ() - this.zCloak;
            if (x > 10.0 || x < -10.0) { this.xCloak = this.xCloakO = e.getX(); } else { this.xCloak += x * 0.25; }
            if (y > 10.0 || y < -10.0) { this.yCloak = this.yCloakO = e.getY(); } else { this.yCloak += y * 0.25; }
            if (z > 10.0 || z < -10.0) { this.zCloak = this.zCloakO = e.getZ(); } else { this.zCloak += z * 0.25; }
            this.bobO = this.bob;
            float target = e.onGround() && !e.isDeadOrDying() ? (float) Math.min(0.1, e.getDeltaMovement().horizontalDistance()) : 0.0F;
            this.bob = this.bob + (target - this.bob) * 0.4F;
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, Mannequin entity, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible() || !entity.isModelPartShown(PlayerModelPart.CAPE)) {
            return;
        }
        PlayerSkin skin = Minecraft.getInstance().getSkinManager().getInsecureSkin(entity.getProfile().gameProfile());
        if (skin.capeTexture() == null) {
            return;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(Items.ELYTRA)) {
            return;
        }
        State s = STATES.computeIfAbsent(entity, k -> new State());
        while (s.lastTick < entity.tickCount) {
            s.lastTick = s.lastTick == Integer.MIN_VALUE ? entity.tickCount : s.lastTick + 1;
            s.tick(entity);
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, 0.125F);
        if (chest.getItem() instanceof ArmorItem) {
            poseStack.translate(0.0F, -0.053125F, 0.06875F);
        }
        double dx = Mth.lerp(partialTicks, s.xCloakO, s.xCloak) - Mth.lerp(partialTicks, entity.xo, entity.getX());
        double dy = Mth.lerp(partialTicks, s.yCloakO, s.yCloak) - Mth.lerp(partialTicks, entity.yo, entity.getY());
        double dz = Mth.lerp(partialTicks, s.zCloakO, s.zCloak) - Mth.lerp(partialTicks, entity.zo, entity.getZ());
        float yBodyRot = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        double fx = Mth.sin(yBodyRot * (float) (Math.PI / 180.0));
        double fz = -Mth.cos(yBodyRot * (float) (Math.PI / 180.0));
        float flap = Mth.clamp((float) dy * 10.0F, -6.0F, 32.0F);
        float fallFlying = entity.isFallFlying() ? Mth.clamp((entity.getFallFlyingTicks() + partialTicks) * (entity.getFallFlyingTicks() + partialTicks) / 100.0F, 0.0F, 1.0F) : 0.0F;
        float lean = Mth.clamp((float) (dx * fx + dz * fz) * 100.0F * (1.0F - fallFlying), 0.0F, 150.0F);
        float lean2 = Mth.clamp((float) (dx * fz - dz * fx) * 100.0F, -20.0F, 20.0F);
        float bob = Mth.lerp(partialTicks, s.bobO, s.bob);
        flap += Mth.sin(Mth.lerp(partialTicks, entity.walkDistO, entity.walkDist) * 6.0F) * 32.0F * bob;
        if (entity.isCrouching()) {
            flap += 25.0F;
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(6.0F + lean / 2.0F + flap));
        poseStack.mulPose(Axis.ZP.rotationDegrees(lean2 / 2.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - lean2 / 2.0F));
        VertexConsumer consumer = buffer.getBuffer(RenderType.entitySolid(skin.capeTexture()));
        this.getParentModel().renderCloak(poseStack, consumer, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
