package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.EquipEvents;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.SaddleItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ENG-D02: a mount with an inventory saddle slot already emits EQUIP from its slot change, once, as natively. */
@Mixin(SaddleItem.class)
public abstract class SaddleItemEventMixin {
    @WrapWithCondition(method = "interactLivingEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;gameEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;)V"))
    private boolean vbp$slotEmitsIt(Level level, Entity source, Holder<GameEvent> event, Vec3 pos) {
        return !(EquipEvents.on() && EquipEvents.inventorySaddle(source));
    }
}
