package com.coolfreeze23.vbparity.vbabies.humanoid;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.world.entity.monster.ZombieVillager;

/**
 * Native 26.2 BabyZombieVillagerModel: the 1.21.1 ZombieVillagerModel animation on the native baby mesh (hat, hat_rim and
 * nose under the head), native positions. hatVisible hides the whole head like native's no-hat baby layer.
 */
public class BabyZombieVillagerModel extends ZombieVillagerModel<ZombieVillager> implements NativeBabyHumanoid {
    private final ModelPart realRoot;
    @Nullable
    private BabyArmor armor;

    public BabyZombieVillagerModel(ModelPart root) {
        super(NativeBabyHumanoid.view(root, Map.of("hat", standInHat(root)), "head", "body", "right_arm", "left_arm", "right_leg", "left_leg"));
        this.realRoot = root;
    }

    /** 1.21.1 ZombieVillagerModel reads hat/hat_rim from a root-level hat. */
    private static ModelPart standInHat(ModelPart root) {
        ModelPart head = root.getChild("head");
        return new ModelPart(java.util.List.of(), Map.of("hat_rim", head.hasChild("hat_rim") ? head.getChild("hat_rim") : NativeBabyHumanoid.empty()));
    }

    public BabyZombieVillagerModel withArmor(BabyArmor armor) {
        this.armor = armor;
        return this;
    }

    @Override
    public ModelPart vbp$root() {
        return this.realRoot;
    }

    @Override
    @Nullable
    public BabyArmor vbp$armor() {
        return this.armor;
    }

    @Override
    public void setupAnim(ZombieVillager entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        NativeBabyHumanoid.resetAll(this.realRoot);
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        NativeBabyHumanoid.nativePositions(this, entity, true);
    }

    @Override
    public void hatVisible(boolean visible) {
        super.hatVisible(visible);
        this.head.visible = visible;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.realRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
