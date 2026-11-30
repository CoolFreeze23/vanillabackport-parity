package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native AdultWolfModel mesh: the right legs use the mirrored leg texture (wolf and wolf armor). */
@Mixin(WolfModel.class)
public abstract class WolfModelMixin {
    @Inject(method = "createMeshDefinition", at = @At("RETURN"))
    private static void vbp$mirroredRightLegs(CubeDeformation deformation, CallbackInfoReturnable<MeshDefinition> cir) {
        if (!AdultModels.on()) {
            return;
        }
        CubeListBuilder rightLeg = CubeListBuilder.create().mirror().texOffs(0, 18).addBox(0.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, deformation);
        cir.getReturnValue().getRoot().addOrReplaceChild("right_hind_leg", rightLeg, PartPose.offset(-2.5F, 16.0F, 7.0F));
        cir.getReturnValue().getRoot().addOrReplaceChild("right_front_leg", rightLeg, PartPose.offset(-2.5F, 16.0F, -4.0F));
    }
}
