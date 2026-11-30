package com.coolfreeze23.vbparity.vui.mixin.menu;

import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native HorseInventoryMenu body slot: active when the mount can use the body slot and is in
 * {@code #minecraft:can_wear_horse_armor} or is a llama (1.21.1: canUseSlot(BODY) alone).
 */
@Mixin(targets = "net.minecraft.world.inventory.HorseInventoryMenu$2")
public abstract class HorseArmorSlotMixin {
    @Shadow
    @Final
    AbstractHorse val$horse;

    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void vbp$tagActive(CallbackInfoReturnable<Boolean> cir) {
        if (NativeMenus.on()) {
            cir.setReturnValue(NativeMenus.armorSlotActive(this.val$horse));
        }
    }
}
