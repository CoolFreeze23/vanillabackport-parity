package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.model.BeeModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native BeeModel starts every frame from the rest pose: a bee standing on the ground or flying angry sits at its rest
 * height, where 1.21.1 keeps the bobbing height of whatever bee was drawn before (up to 0.9 px off).
 */
@Mixin(BeeModel.class)
public abstract class BeeModelMixin {
    @Shadow @Final private ModelPart bone;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/Bee;FFFFF)V", at = @At("HEAD"))
    private void vbp$restHeight(Bee entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (AdultModels.on()) {
            this.bone.y = 19.0F;
        }
    }
}
