package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VP-UI14: an anvil-named item frame, glow item frame or painting becomes a named entity (native createDefaultStackConfig). */
@Mixin(HangingEntityItem.class)
public abstract class HangingEntityItemMixin {
    @WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/decoration/HangingEntity;survives()Z"))
    private boolean vbp$keepName(HangingEntity entity, Operation<Boolean> original, @Local(argsOnly = true) UseOnContext context) {
        if (ParityConfig.NATIVE_NAMED_HANGING_ENTITIES.get()) {
            Component name = context.getItemInHand().get(DataComponents.CUSTOM_NAME);
            if (name != null) {
                entity.setCustomName(name);
            }
        }
        return original.call(entity);
    }
}
