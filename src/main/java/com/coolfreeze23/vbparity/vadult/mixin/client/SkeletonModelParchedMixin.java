package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.skeleton.Parched;
import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native HumanoidModel starts from the mesh pose instead of forcing the arms to x = -5/5, so the parched (whose mesh
 * puts its thicker arms at -5.5/5.5) keeps them half a pixel further out unless an attack swing moves them.
 */
@Mixin(SkeletonModel.class)
public abstract class SkeletonModelParchedMixin<T extends Mob> extends HumanoidModel<T> {
    protected SkeletonModelParchedMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/Mob;FFFFF)V", at = @At("TAIL"))
    private void vbp$parchedArms(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof Parched && this.attackTime <= 0.0F && AdultModels.on()) {
            this.rightArm.x = -5.5F;
            this.leftArm.x = 5.5F;
        }
    }
}
