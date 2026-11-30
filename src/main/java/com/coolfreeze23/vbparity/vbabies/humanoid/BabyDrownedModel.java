package com.coolfreeze23.vbparity.vbabies.humanoid;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.model.DrownedModel;
import net.minecraft.world.entity.monster.Drowned;

/** Native 26.2 BabyDrownedModel (BabyZombieModel mesh) with the 1.21.1 DrownedModel animation, native positions. */
public class BabyDrownedModel extends DrownedModel<Drowned> implements NativeBabyHumanoid {
    private final ModelPart realRoot;
    @Nullable
    private BabyArmor armor;

    public BabyDrownedModel(ModelPart root) {
        super(NativeBabyHumanoid.view(root, Map.of("hat", NativeBabyHumanoid.empty()), "head", "body", "right_arm", "left_arm", "right_leg", "left_leg"));
        this.realRoot = root;
    }

    public BabyDrownedModel withArmor(BabyArmor armor) {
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
    public void setupAnim(Drowned entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        NativeBabyHumanoid.resetAll(this.realRoot);
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        NativeBabyHumanoid.nativePositions(this, entity, true);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.realRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
