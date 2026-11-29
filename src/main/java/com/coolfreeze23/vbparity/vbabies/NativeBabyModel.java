package com.coolfreeze23.vbparity.vbabies;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Base of the ported native baby models. Like native {@code Model.setupAnim}, every frame starts from the rest pose of
 * the baby mesh, and the animation formulas are the native ones (which add to or replace the rest pose), so the baby
 * proportions of the native mesh are kept. {@link #partialTick} is captured in prepareMobModel for the native render
 * state values that are interpolated.
 */
public abstract class NativeBabyModel<T extends LivingEntity> extends HierarchicalModel<T> {
    protected final ModelPart root;
    protected float partialTick;

    protected NativeBabyModel(ModelPart root) {
        this.root = root;
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    protected void reset() {
        this.root.getAllParts().forEach(ModelPart::resetPose);
    }

    /** Native Mth.rotLerpRad (not in 1.21.1). */
    public static float rotLerpRad(float a, float from, float to) {
        float diff = to - from;
        while (diff < (float) -Math.PI) {
            diff += (float) (Math.PI * 2);
        }
        while (diff >= (float) Math.PI) {
            diff -= (float) (Math.PI * 2);
        }
        return from + a * diff;
    }

    /** Native QuadrupedModel.setupAnim. */
    protected static void quadruped(ModelPart head, ModelPart rightHind, ModelPart leftHind, ModelPart rightFront, ModelPart leftFront,
                                    float pos, float speed, float yRot, float xRot) {
        head.xRot = xRot * (float) (Math.PI / 180.0);
        head.yRot = yRot * (float) (Math.PI / 180.0);
        rightHind.xRot = Mth.cos(pos * 0.6662F) * 1.4F * speed;
        leftHind.xRot = Mth.cos(pos * 0.6662F + (float) Math.PI) * 1.4F * speed;
        rightFront.xRot = Mth.cos(pos * 0.6662F + (float) Math.PI) * 1.4F * speed;
        leftFront.xRot = Mth.cos(pos * 0.6662F) * 1.4F * speed;
    }
}
