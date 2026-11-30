package com.coolfreeze23.vbparity.engine.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.AbstractNautilus;
import com.coolfreeze23.vbparity.engine.EquipEvents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ENG-D02: the VB nautilus saddle slot behaves like the native SADDLE equipment slot. */
@Mixin(value = AbstractNautilus.class, remap = false)
public abstract class AbstractNautilusSaddleEventMixin {
    @Shadow
    protected SimpleContainer inventory;
    @Unique
    private ItemStack vbp$lastSaddle = ItemStack.EMPTY;

    @Inject(method = "containerChanged", at = @At("TAIL"))
    private void vbp$saddleEvent(Container container, CallbackInfo ci) {
        ItemStack saddle = this.inventory.getItem(0);
        EquipEvents.saddleSlotChanged((AbstractNautilus) (Object) this, this.vbp$lastSaddle, saddle);
        this.vbp$lastSaddle = saddle.copy();
    }
}
