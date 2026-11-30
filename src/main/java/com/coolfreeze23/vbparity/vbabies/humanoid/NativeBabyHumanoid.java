package com.coolfreeze23.vbparity.vbabies.humanoid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * A ported native 26.2 humanoid baby model (CL-11). The baked native mesh is rendered as is (no 1.21.1 young scaling);
 * the 1.21.1 model class it extends is built on a "view" of that mesh, which adds empty stand-ins for the parts the
 * 1.21.1 constructors look up but the native baby mesh does not have (root-level hat, player sleeves, ...).
 */
public interface NativeBabyHumanoid {
    /** The baked native mesh. */
    ModelPart vbp$root();

    /** The native baby armour models (helmet, chestplate, leggings, boots), or null for an armour model itself. */
    @Nullable
    BabyArmor vbp$armor();

    /** Native AgeableMobRenderer baby armour set: one model per slot, animated like the body. */
    record BabyArmor(HumanoidModel<?> head, HumanoidModel<?> chest, HumanoidModel<?> legs, HumanoidModel<?> feet) {
        public HumanoidModel<?> get(net.minecraft.world.entity.EquipmentSlot slot) {
            return switch (slot) {
                case HEAD -> this.head;
                case CHEST -> this.chest;
                case LEGS -> this.legs;
                case FEET -> this.feet;
                default -> throw new IllegalStateException("No model for slot: " + slot);
            };
        }
    }

    static ModelPart empty() {
        return new ModelPart(List.of(), Map.of());
    }

    /** A root holding the real parts of {@code real} named in {@code names} plus the given stand-ins. */
    static ModelPart view(ModelPart real, Map<String, ModelPart> standIns, String... names) {
        Map<String, ModelPart> children = new HashMap<>(standIns);
        for (String name : names) {
            if (real.hasChild(name)) {
                children.put(name, real.getChild(name));
            } else {
                children.putIfAbsent(name, empty());
            }
        }
        return new ModelPart(List.of(), children);
    }

    static void resetAll(ModelPart root) {
        root.getAllParts().forEach(ModelPart::resetPose);
    }

    private static void restoreOffset(ModelPart part) {
        PartPose pose = part.getInitialPose();
        part.x = pose.x;
        part.y = pose.y;
        part.z = pose.z;
    }

    /**
     * After the 1.21.1 HumanoidModel.setupAnim (which writes adult part positions): native HumanoidModel.setupAnim positions
     * on the baby mesh. Native starts from the mesh pose and only moves parts for the attack swing
     * ({@code 5 * ageScale} around the body) and crouching (+4 / +4.2 / +3.2).
     */
    static void nativePositions(HumanoidModel<?> model, LivingEntity entity, boolean attackMovesArms) {
        restoreOffset(model.head);
        restoreOffset(model.body);
        restoreOffset(model.rightArm);
        restoreOffset(model.leftArm);
        restoreOffset(model.rightLeg);
        restoreOffset(model.leftLeg);
        if (attackMovesArms && model.attackTime > 0.0F) {
            float ageScale = entity.getAgeScale();
            float bodyYRot = model.body.yRot;
            model.rightArm.z = Mth.sin(bodyYRot) * 5.0F * ageScale;
            model.rightArm.x = -Mth.cos(bodyYRot) * 5.0F * ageScale;
            model.leftArm.z = -Mth.sin(bodyYRot) * 5.0F * ageScale;
            model.leftArm.x = Mth.cos(bodyYRot) * 5.0F * ageScale;
        }
        if (model.crouching) {
            model.rightLeg.z += 4.0F;
            model.leftLeg.z += 4.0F;
            model.head.y += 4.2F;
            model.body.y += 3.2F;
            model.leftArm.y += 3.2F;
            model.rightArm.y += 3.2F;
        }
    }
}
