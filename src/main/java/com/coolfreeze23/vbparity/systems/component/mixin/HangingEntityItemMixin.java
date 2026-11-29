package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.VariantComponents;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native {@code HangingEntityItem.useOn}: the placed painting takes the stack's {@code painting/variant}, before the
 * entity data and the survival check, as {@code createDefaultStackConfig} natively does.
 */
@Mixin(HangingEntityItem.class)
public abstract class HangingEntityItemMixin {
    @Inject(method = "useOn",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private void vbp$paintingVariant(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir, @Local HangingEntity entity) {
        ItemStack stack = context.getItemInHand();
        if (NativeComponents.on() && NativeComponents.active(VariantComponents.PAINTING_VARIANT) != null) {
            VariantComponents.applyAll(entity, stack);
        }
    }
}
