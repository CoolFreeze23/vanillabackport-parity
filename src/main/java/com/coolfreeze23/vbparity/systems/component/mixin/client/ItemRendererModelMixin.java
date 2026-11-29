package com.coolfreeze23.vbparity.systems.component.mixin.client;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.ItemModelShaper;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native {@code item_model}: the stack renders with the item model of that id (1.21.1 keeps one inventory model per item
 * id, so the id is looked up as {@code <id>#inventory}; an id without a model renders as the missing model, as natively).
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererModelMixin {
    @WrapOperation(method = "getModel",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemModelShaper;getItemModel(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/client/resources/model/BakedModel;"))
    private BakedModel vbp$itemModel(ItemModelShaper shaper, ItemStack stack, Operation<BakedModel> original) {
        ResourceLocation id = NativeComponents.get(stack, NativeComponents.ITEM_MODEL);
        if (id == null) {
            return original.call(shaper, stack);
        }
        return shaper.getModelManager().getModel(ModelResourceLocation.inventory(id));
    }
}
