package com.coolfreeze23.vbparity.vbabies.humanoid;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;

/**
 * Native 26.2 BabyVillagerModel with the native VillagerModel.setupAnim (same formulas as 1.21.1), run on the native
 * baby mesh (hat, hat_rim and nose under the head; arms part "arms"). hatVisible(false) hides the whole head, which is
 * what native's no-hat baby layer (head cleared recursively) draws.
 */
public class BabyVillagerModel extends VillagerModel<Villager> {
    private final ModelPart realRoot;
    private final ModelPart realHead;
    private final ModelPart realRightLeg;
    private final ModelPart realLeftLeg;
    private final ModelPart arms;

    public BabyVillagerModel(ModelPart root) {
        super(standInRoot(root));
        this.realRoot = root;
        this.realHead = root.getChild("head");
        this.realRightLeg = root.getChild("right_leg");
        this.realLeftLeg = root.getChild("left_leg");
        this.arms = root.getChild("arms");
    }

    /** 1.21.1 VillagerModel reads head/hat/hat_rim as a chain and nose under the head. */
    private static ModelPart standInRoot(ModelPart root) {
        ModelPart head = root.getChild("head");
        ModelPart hat = new ModelPart(List.of(), Map.of("hat_rim", head.getChild("hat_rim")));
        ModelPart standInHead = new ModelPart(List.of(), Map.of("hat", hat, "nose", head.getChild("nose")));
        return new ModelPart(List.of(), Map.of("head", standInHead, "right_leg", root.getChild("right_leg"), "left_leg", root.getChild("left_leg")));
    }

    public ModelPart arms() {
        return this.arms;
    }

    @Override
    public ModelPart root() {
        return this.realRoot;
    }

    @Override
    public ModelPart getHead() {
        return this.realHead;
    }

    @Override
    public void hatVisible(boolean visible) {
        this.realHead.visible = visible;
    }

    @Override
    public void setupAnim(Villager entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        NativeBabyHumanoid.resetAll(this.realRoot);
        boolean unhappy = entity instanceof AbstractVillager villager && villager.getUnhappyCounter() > 0;
        this.realHead.yRot = netHeadYaw * (float) (Math.PI / 180.0);
        this.realHead.xRot = headPitch * (float) (Math.PI / 180.0);
        if (unhappy) {
            this.realHead.zRot = 0.3F * Mth.sin(0.45F * ageInTicks);
            this.realHead.xRot = 0.4F;
        } else {
            this.realHead.zRot = 0.0F;
        }
        this.realRightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount * 0.5F;
        this.realLeftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount * 0.5F;
        this.realRightLeg.yRot = 0.0F;
        this.realLeftLeg.yRot = 0.0F;
    }
}
