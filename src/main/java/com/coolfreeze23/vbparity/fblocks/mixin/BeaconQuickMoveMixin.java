package com.coolfreeze23.vbparity.fblocks.mixin;

import com.coolfreeze23.vbparity.fblocks.FBlocks;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-ITEMS-02: native BeaconMenu.quickMoveStack moves an item into the payment slot only when the slot is empty and
 * the clicked stack is a single payment item; anything else moves between inventory and hotbar. NeoForge's change puts
 * one item of any stack into the slot. Body ported from native 26.2 (slot 0 is the payment slot).
 */
@Mixin(BeaconMenu.class)
public abstract class BeaconQuickMoveMixin extends AbstractContainerMenu {
    protected BeaconQuickMoveMixin(MenuType<?> type, int containerId) {
        super(type, containerId);
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeQuickMove(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        if (!FBlocks.on(ParityConfig.NATIVE_BEACON_SHIFT_CLICK)) {
            return;
        }
        ItemStack clicked = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            Slot paymentSlot = this.slots.get(0);
            ItemStack stack = slot.getItem();
            clicked = stack.copy();
            if (slotIndex == 0) {
                if (!this.moveItemStackTo(stack, 1, 37, true)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }

                slot.onQuickCraft(stack, clicked);
            } else if (!paymentSlot.hasItem() && paymentSlot.mayPlace(stack) && stack.getCount() == 1) {
                if (!this.moveItemStackTo(stack, 0, 1, false)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }
            } else if (slotIndex >= 1 && slotIndex < 28) {
                if (!this.moveItemStackTo(stack, 28, 37, false)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }
            } else if (slotIndex >= 28 && slotIndex < 37) {
                if (!this.moveItemStackTo(stack, 1, 28, false)) {
                    cir.setReturnValue(ItemStack.EMPTY);
                    return;
                }
            } else if (!this.moveItemStackTo(stack, 1, 37, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stack.getCount() == clicked.getCount()) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }

            slot.onTake(player, stack);
        }

        cir.setReturnValue(clicked);
    }
}
