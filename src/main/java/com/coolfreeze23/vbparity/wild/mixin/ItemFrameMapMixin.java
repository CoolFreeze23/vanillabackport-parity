package com.coolfreeze23.vbparity.wild.mixin;

import com.coolfreeze23.vbparity.wild.map.NativeMaps;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * WILD-12 / WILD-13: native ItemFrame#interact checks the 256-frames tracking limit for any map; 1.21.1 only for
 * filled_map. Held-map rendering, frame rendering, map updates (ServerEntity) and decorations go by MapItem or the map_id
 * component already, so the native map items need nothing else there.
 */
@Mixin(ItemFrame.class)
public abstract class ItemFrameMapMixin {
    @WrapOperation(method = "interact", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$nativeMapItems(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || NativeMaps.isNativeMap(stack);
    }
}
