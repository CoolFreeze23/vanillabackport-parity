package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Native sheep dyeing: the dye item's {@code dye} component gives the colour. */
@Mixin(DyeItem.class)
public abstract class DyeItemSheepMixin {
    @ModifyArg(method = "interactLivingEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Sheep;setColor(Lnet/minecraft/world/item/DyeColor;)V"))
    private DyeColor vbp$sheepDye(DyeColor original, @Local(argsOnly = true) ItemStack stack) {
        DyeColor dye = NativeComponents.get(stack, NativeComponents.DYE);
        return dye != null ? dye : original;
    }
}
