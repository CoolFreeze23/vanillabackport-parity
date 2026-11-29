package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native wolf and cat collar dyeing: the dye item's {@code dye} component gives the colour. */
@Mixin({Wolf.class, Cat.class})
public abstract class DyeComponentMixin {
    @WrapOperation(method = "mobInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DyeItem;getDyeColor()Lnet/minecraft/world/item/DyeColor;"))
    private DyeColor vbp$collarDye(DyeItem item, Operation<DyeColor> original, @Local(argsOnly = true) Player player,
                                   @Local(argsOnly = true) InteractionHand hand) {
        DyeColor dye = NativeComponents.get(player.getItemInHand(hand), NativeComponents.DYE);
        return dye != null ? dye : original.call(item);
    }
}
