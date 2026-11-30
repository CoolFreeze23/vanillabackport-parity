package com.coolfreeze23.vbparity.vclient.ber.mixin;

import com.coolfreeze23.vbparity.vclient.ber.NativeBer;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native ChestModel.createDoubleBodyRight/LeftLayer: the two halves of a double chest have no faces on the side where
 * they meet (right half: no east faces, left half: no west faces). VB's copper chests use the same layers.
 */
@Mixin(ChestRenderer.class)
public abstract class ChestRendererLayerMixin {
    @Inject(method = "createDoubleBodyRightLayer", at = @At("HEAD"), cancellable = true)
    private static void vbparity$nativeRight(CallbackInfoReturnable<LayerDefinition> cir) {
        if (NativeBer.on()) {
            cir.setReturnValue(vbparity$doubleLayer(EnumSet.complementOf(EnumSet.of(Direction.EAST)), 1.0F, 15.0F));
        }
    }

    @Inject(method = "createDoubleBodyLeftLayer", at = @At("HEAD"), cancellable = true)
    private static void vbparity$nativeLeft(CallbackInfoReturnable<LayerDefinition> cir) {
        if (NativeBer.on()) {
            cir.setReturnValue(vbparity$doubleLayer(EnumSet.complementOf(EnumSet.of(Direction.WEST)), 0.0F, 0.0F));
        }
    }

    private static LayerDefinition vbparity$doubleLayer(Set<Direction> visibleFaces, float x, float lockX) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bottom", CubeListBuilder.create().texOffs(0, 19).addBox(x, 0.0F, 1.0F, 15.0F, 10.0F, 14.0F, visibleFaces), PartPose.ZERO);
        root.addOrReplaceChild(
            "lid", CubeListBuilder.create().texOffs(0, 0).addBox(x, 0.0F, 0.0F, 15.0F, 5.0F, 14.0F, visibleFaces), PartPose.offset(0.0F, 9.0F, 1.0F)
        );
        root.addOrReplaceChild(
            "lock", CubeListBuilder.create().texOffs(0, 0).addBox(lockX, -2.0F, 14.0F, 1.0F, 4.0F, 1.0F, visibleFaces), PartPose.offset(0.0F, 9.0F, 1.0F)
        );
        return LayerDefinition.create(mesh, 64, 64);
    }
}
