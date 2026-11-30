package com.coolfreeze23.vbparity.vui.mixin.menu;

import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native HorseInventoryMenu saddle slot: active when the mount can use the saddle slot and is in
 * {@code #minecraft:can_equip_saddle} (1.21.1: AbstractHorse.isSaddleable, false for llamas whatever the tag says).
 */
@Mixin(targets = "net.minecraft.world.inventory.HorseInventoryMenu$1")
public abstract class HorseSaddleSlotMixin {
    @Shadow
    @Final
    AbstractHorse val$horse;

    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void vbp$tagActive(CallbackInfoReturnable<Boolean> cir) {
        if (NativeMenus.on()) {
            cir.setReturnValue(NativeMenus.saddleSlotActive(this.val$horse));
        }
    }

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void vbp$tagMayPlace(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (NativeMenus.on()) {
            cir.setReturnValue(stack.is(Items.SADDLE) && !((net.minecraft.world.inventory.Slot) (Object) this).hasItem()
                && NativeMenus.saddleSlotActive(this.val$horse));
        }
    }
}
