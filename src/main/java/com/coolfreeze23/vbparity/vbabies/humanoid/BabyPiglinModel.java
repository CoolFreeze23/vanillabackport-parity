package com.coolfreeze23.vbparity.vbabies.humanoid;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.PiglinModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinArmPose;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 BabyPiglinModel / BabyZombifiedPiglinModel: the 1.21.1 PiglinModel animation on the native baby mesh, then
 * native positions, the native baby ear angle (5 degrees, AbstractPiglinModel) and the native dance offsets (added to
 * the mesh pose, PiglinModel).
 */
public class BabyPiglinModel extends PiglinModel<Mob> implements NativeBabyHumanoid {
    private static final float BABY_EAR_ANGLE = 5.0F * (float) (Math.PI / 180.0);
    private final ModelPart realRoot;
    private final ModelPart leftEarPart;
    @Nullable
    private BabyArmor armor;

    public BabyPiglinModel(ModelPart root) {
        super(NativeBabyHumanoid.view(root, standIns(), "head", "body", "right_arm", "left_arm", "right_leg", "left_leg"));
        this.realRoot = root;
        this.leftEarPart = this.head.getChild("left_ear");
    }

    /** Parts the 1.21.1 PlayerModel/HumanoidModel constructors look up. */
    private static Map<String, ModelPart> standIns() {
        Map<String, ModelPart> map = new HashMap<>();
        for (String name : new String[]{"hat", "ear", "cloak", "left_sleeve", "right_sleeve", "left_pants", "right_pants", "jacket"}) {
            map.put(name, NativeBabyHumanoid.empty());
        }
        return map;
    }

    public BabyPiglinModel withArmor(BabyArmor armor) {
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
    public void setupAnim(Mob entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        NativeBabyHumanoid.resetAll(this.realRoot);
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean meleeSwing = this.attackTime > 0.0F && entity instanceof Piglin piglin && piglin.getArmPose() == PiglinArmPose.ATTACKING_WITH_MELEE_WEAPON;
        NativeBabyHumanoid.nativePositions(this, entity, !meleeSwing);
        // AbstractPiglinModel.setupAnim with the baby ear angle.
        float frequency = ageInTicks * 0.1F + limbSwing * 0.5F;
        float amplitude = 0.08F + limbSwingAmount * 0.4F;
        this.leftEarPart.zRot = -BABY_EAR_ANGLE - Mth.cos(frequency * 1.2F) * amplitude;
        this.rightEar.zRot = BABY_EAR_ANGLE + Mth.cos(frequency) * amplitude;
        if (entity instanceof AbstractPiglin piglin && piglin.getArmPose() == PiglinArmPose.DANCING) {
            float dancePos = ageInTicks / 60.0F;
            this.rightEar.zRot = (float) (Math.PI / 6) + (float) (Math.PI / 180.0) * Mth.sin(dancePos * 30.0F) * 10.0F;
            this.leftEarPart.zRot = (float) (-Math.PI / 6) - (float) (Math.PI / 180.0) * Mth.cos(dancePos * 30.0F) * 10.0F;
            this.head.x = this.head.x + Mth.sin(dancePos * 10.0F);
            this.head.y = this.head.y + (Mth.sin(dancePos * 40.0F) + 0.4F);
            this.rightArm.y = this.rightArm.y + (Mth.sin(dancePos * 40.0F) * 0.5F - 0.5F);
            this.leftArm.y = this.leftArm.y + (Mth.sin(dancePos * 40.0F) * 0.5F + 0.5F);
            this.body.y = this.body.y + Mth.sin(dancePos * 40.0F) * 0.35F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.realRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
