package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.LClient;
import com.coolfreeze23.vbparity.lclient.client.NativeDroppedItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native 26.2 dropped-item hover height and stacking (switch native_dropped_items); see NativeDroppedItem. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererNativeMixin extends EntityRenderer<ItemEntity> {
    @Shadow
    @Final
    private ItemRenderer itemRenderer;
    @Shadow
    @Final
    private RandomSource random;

    protected ItemEntityRendererNativeMixin(EntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(
        method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void vbp$nativeLayout(ItemEntity entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!LClient.droppedItems()) {
            return;
        }
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) {
            return;
        }
        BakedModel model = this.itemRenderer.getModel(stack, entity.level(), null, entity.getId());
        AABB box = NativeDroppedItem.bounds(model, stack);
        if (box == null) {
            return;
        }
        ci.cancel();
        pose.pushPose();
        float age = entity.tickCount + partialTicks;
        boolean shouldBob = IClientItemExtensions.of(stack).shouldBobAsEntity(stack);
        float bob = shouldBob ? Mth.sin(age / 10.0F + entity.bobOffs) * 0.1F + 0.1F : 0.0F;
        pose.translate(0.0F, bob + NativeDroppedItem.lift(box), 0.0F);
        pose.mulPose(Axis.YP.rotation(age / 20.0F + entity.bobOffs));
        this.random.setSeed(ItemEntityRenderer.getSeedForItemStack(stack));
        NativeDroppedItem.renderCluster(this.itemRenderer, pose, buffers, light, stack, model, this.random,
            vbp$renderedAmount(stack.getCount()), box);
        pose.popPose();
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    /** Same as ItemEntityRenderer.getRenderedAmount (package-private there). */
    private static int vbp$renderedAmount(int count) {
        if (count <= 1) {
            return 1;
        } else if (count <= 16) {
            return 2;
        } else if (count <= 32) {
            return 3;
        } else {
            return count <= 48 ? 4 : 5;
        }
    }
}
