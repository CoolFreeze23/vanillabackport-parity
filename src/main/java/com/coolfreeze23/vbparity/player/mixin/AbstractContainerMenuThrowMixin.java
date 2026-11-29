package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-IC03 (native_ctrl_q): Ctrl+Q over a slot throws the whole stack and, like the current game, keeps taking and
 * throwing (same amount each time) while the slot refills with the same item, so a crafting result keeps crafting.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuThrowMixin {
    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @Shadow
    public abstract ItemStack getCarried();

    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void vbp$repeatThrow(int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        if (clickType != ClickType.THROW || button != 1 || slotId < 0 || !this.getCarried().isEmpty() || !ParityConfig.NATIVE_CTRL_Q.get()) {
            return;
        }
        ci.cancel();
        Slot slot = this.slots.get(slotId);
        int amount = slot.getItem().getCount();
        ItemStack taken = slot.safeTake(amount, Integer.MAX_VALUE, player);
        player.drop(taken, true);
        while (!taken.isEmpty() && ItemStack.isSameItem(slot.getItem(), taken)) {
            taken = slot.safeTake(amount, Integer.MAX_VALUE, player);
            player.drop(taken, true);
        }
    }
}
