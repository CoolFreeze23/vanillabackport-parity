package com.coolfreeze23.vbparity.vmodels.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.client.model.LavaSlimeModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * CL-12: native MagmaCubeModel mesh. Each of the eight slices has its own 64x9 strip of the 64x64 native
 * magmacube.png (shipped in the native_mob_models pack): slices 1-3 below each other at u 0, slices 4-7 at u 32;
 * the inside cube moves to (24, 40). The squish animation is unchanged.
 */
@Mixin(LavaSlimeModel.class)
public abstract class LavaSlimeModelMixin {
    @Inject(method = "createBodyLayer", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeMesh(CallbackInfoReturnable<LayerDefinition> cir) {
        if (!ParityConfig.NATIVE_MOB_MODELS.get()) {
            return;
        }
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int i = 0; i < 8; i++) {
            int u = 0;
            int v = 0;
            if (i > 0 && i < 4) {
                v += 9 * i;
            } else if (i > 3) {
                u = 32;
                v += 9 * i - 36;
            }
            root.addOrReplaceChild("cube" + i, CubeListBuilder.create().texOffs(u, v).addBox(-4.0F, 16 + i, -4.0F, 8.0F, 1.0F, 8.0F), PartPose.ZERO);
        }
        root.addOrReplaceChild("inside_cube", CubeListBuilder.create().texOffs(24, 40).addBox(-2.0F, 18.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.ZERO);
        cir.setReturnValue(LayerDefinition.create(mesh, 64, 64));
    }
}
