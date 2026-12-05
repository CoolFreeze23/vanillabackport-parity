package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.fformats.format.ItemDefinition;
import com.mojang.blaze3d.vertex.PoseStack;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The entry points of the item-definition mixins. */
public final class FfItemModels {
    private FfItemModels() {
    }

    /** ItemRenderer.getModel: the definition-driven model of a stack that has a definition, else null (1.21.1 path). */
    @Nullable
    public static BakedModel forStack(ItemStack stack, @Nullable Level level, @Nullable LivingEntity entity, int seed) {
        ItemDefinition definition = ItemDefinitions.find(stack);
        return definition == null ? null : new FfStackModel(definition, stack, level, entity, seed);
    }

    /** ItemRenderer.render: draws a definition-driven model; false leaves the 1.21.1 render to run. */
    public static boolean render(ItemRenderer renderer, BakedModel model, ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                 PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(model instanceof FfStackModel ff)) {
            return false;
        }
        if (!stack.isEmpty()) {
            FfItemRenderer.render(renderer, ff, stack, context, leftHand, pose, buffers, light, overlay);
        }
        return true;
    }

    /** Native ItemModelResolver.shouldPlaySwapAnimation. */
    public static boolean handAnimationOnSwap(ItemStack stack) {
        ItemDefinition definition = ItemDefinitions.find(stack);
        return definition == null || definition.properties().handAnimationOnSwap();
    }

    /** Native ItemModelResolver.swapAnimationScale. */
    public static float swapAnimationScale(ItemStack stack) {
        ItemDefinition definition = ItemDefinitions.find(stack);
        return definition == null ? 1.0F : definition.properties().swapAnimationScale();
    }
}
