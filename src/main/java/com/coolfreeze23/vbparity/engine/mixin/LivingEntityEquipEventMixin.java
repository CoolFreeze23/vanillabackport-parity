package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.EquipEvents;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** ENG-D02: a stack with the native equippable component (saddles, harnesses) gives EQUIP, not UNEQUIP. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityEquipEventMixin {
    @ModifyArg(method = "onEquipItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;gameEvent(Lnet/minecraft/core/Holder;)V"))
    private Holder<GameEvent> vbp$nativeEquipEvent(Holder<GameEvent> event, @Local(argsOnly = true, ordinal = 1) ItemStack newItem) {
        return event == GameEvent.UNEQUIP && EquipEvents.on() && EquipEvents.nativeEquippable(newItem) ? GameEvent.EQUIP : event;
    }
}
