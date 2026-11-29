package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-P10: hoglins and zoglins don't override getDefaultDimensions in 1.21.1 (the type box scaled by the age scale);
 * native babies have their own 0.75 x 0.85 box, eye 0.625 and passenger point 0.875.
 * HOS-P13: native Piglin.getSlot maps slots 300-307 to its 8-slot inventory, so commands reach it.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityUndeadMixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBabyHoglin(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof Hoglin || self instanceof Zoglin) {
            EntityDimensions dimensions = NativeBabyDimensions.of(self);
            if (dimensions != null) {
                cir.setReturnValue(dimensions);
            }
        }
    }

    @Inject(method = "getSlot", at = @At("HEAD"), cancellable = true)
    private void vbp$piglinInventorySlots(int slot, CallbackInfoReturnable<SlotAccess> cir) {
        if ((Object) this instanceof Piglin piglin && ParityConfig.on(ParityConfig.NATIVE_PIGLIN_INVENTORY_SLOTS)) {
            SimpleContainer inventory = piglin.getInventory();
            int index = slot - 300;
            if (index >= 0 && index < inventory.getContainerSize()) {
                cir.setReturnValue(SlotAccess.forContainer(inventory, index));
            }
        }
    }
}
