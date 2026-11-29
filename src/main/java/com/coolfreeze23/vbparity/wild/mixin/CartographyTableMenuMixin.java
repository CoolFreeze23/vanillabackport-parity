package com.coolfreeze23.vbparity.wild.mixin;

import com.coolfreeze23.vbparity.wild.map.NativeMaps;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * WILD-12 / WILD-13: native CartographyTableMenu. Shift-click moves any map into the map slot (1.21.1: filled_map only),
 * and paper only zooms out maps in #extendable_maps: for a native map item the paper case falls through to native's
 * "not an empty map" branch, which clears the result. Cloning (empty map) and locking (glass pane) work for them.
 */
@Mixin(CartographyTableMenu.class)
public abstract class CartographyTableMenuMixin {
    @Shadow
    @Final
    private ContainerLevelAccess access;
    @Shadow
    @Final
    private ResultContainer resultContainer;

    @WrapOperation(method = "quickMoveStack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$nativeMapItems(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || item == Items.FILLED_MAP && NativeMaps.isNativeMap(stack);
    }

    @Inject(method = "setupResultSlot", at = @At("HEAD"), cancellable = true)
    private void vbp$notExtendable(ItemStack map, ItemStack firstSlotStack, ItemStack resultOutput, CallbackInfo ci) {
        if (firstSlotStack.is(Items.PAPER) && NativeMaps.notExtendable(map)) {
            ci.cancel();
            this.access.execute((level, pos) -> {
                if (MapItem.getSavedData(map, level) != null) {
                    this.resultContainer.removeItemNoUpdate(2);
                    ((AbstractContainerMenu) (Object) this).broadcastChanges();
                }
            });
        }
    }
}
