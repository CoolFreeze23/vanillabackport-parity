package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.EquipEvents;
import com.coolfreeze23.vbparity.misc.mixin.AbstractHorseInventoryAccessor;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ENG-D02: the horse family saddle slot behaves like the native SADDLE equipment slot (EQUIP / UNEQUIP from the mount). */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseSaddleEventMixin {
    @Unique
    private ItemStack vbp$lastSaddle = ItemStack.EMPTY;

    @Inject(method = "containerChanged", at = @At("TAIL"))
    private void vbp$saddleEvent(Container container, CallbackInfo ci) {
        AbstractHorse self = (AbstractHorse) (Object) this;
        ItemStack saddle = ((AbstractHorseInventoryAccessor) self).vbp$inventory().getItem(AbstractHorse.INV_SLOT_SADDLE);
        EquipEvents.saddleSlotChanged(self, this.vbp$lastSaddle, saddle);
        this.vbp$lastSaddle = saddle.copy();
    }
}
