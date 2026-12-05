package com.coolfreeze23.vbparity.frender.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.Items;

/**
 * Native CrossedArmsItemLayer.applyTranslation for adults: the item follows the model's arms part
 * (root + arms, VillagerLikeModel.translateToArms), then rotate 0.75 rad, scale 1.07 and translate (0, 0.13, -0.34).
 * The following 180 degree turn is the one 1.21.1 already does.
 */
public final class NativeCrossedArms {
    private NativeCrossedArms() {
    }

    /** A witch holding a potion keeps 1.21.1's path: it matches native, which skips the arms transform for it. */
    public static boolean applies(LivingEntity entity) {
        return !(entity instanceof Witch && entity.getMainHandItem().is(Items.POTION));
    }

    public static void apply(PoseStack poseStack, EntityModel<?> model) {
        if (model instanceof VillagerModel<?> villager && villager.root().hasChild("arms")) {
            ModelPart root = villager.root();
            root.translateAndRotate(poseStack);
            root.getChild("arms").translateAndRotate(poseStack);
            poseStack.mulPose(Axis.XP.rotation(0.75F));
        } else {
            poseStack.translate(0.0F, 3.0F / 16.0F, -1.0F / 16.0F);
        }
        poseStack.scale(1.07F, 1.07F, 1.07F);
        poseStack.translate(0.0F, 0.13F, -0.34F);
    }
}
