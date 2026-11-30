package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.WitchModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native WitchModel: the nose wobble follows the interpolated age (1.21.1 steps it once per tick with tickCount). */
@Mixin(WitchModel.class)
public abstract class WitchModelMixin<T extends Entity> extends VillagerModel<T> {
    @Shadow private boolean holdingItem;

    protected WitchModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim", at = @At("TAIL"))
    private void vbp$smoothNose(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (this.holdingItem || !AdultModels.on()) {
            return;
        }
        float speed = 0.01F * (float) (entity.getId() % 10);
        this.nose.xRot = Mth.sin(ageInTicks * speed) * 4.5F * (float) (Math.PI / 180.0);
        this.nose.zRot = Mth.cos(ageInTicks * speed) * 2.5F * (float) (Math.PI / 180.0);
    }
}
