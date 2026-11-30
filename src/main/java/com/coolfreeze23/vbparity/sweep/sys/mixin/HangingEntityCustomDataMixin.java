package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.sweep.sys.ItemSpawnComponents;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-UI14 (rest): a placed item frame, glow item frame or painting takes the stack's {@code custom_data} as its
 * {@code data} compound, before the entity data (native createDefaultStackConfig in HangingEntityItem.useOn).
 */
@Mixin(HangingEntityItem.class)
public abstract class HangingEntityCustomDataMixin {
    @Inject(method = "useOn",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private void vbp$customData(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir, @Local HangingEntity entity) {
        if (ItemSpawnComponents.on()) {
            ItemSpawnComponents.applyCustomData(entity, context.getItemInHand());
        }
    }
}
