package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.animals.tame.CollarTags;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.DyeItem;
import org.spongepowered.asm.mixin.injection.Constant;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * PAS-TN-14: collar dyeing also needs the native cat_collar_dyes / wolf_collar_dyes tag (#minecraft:dyes). 1.21.1 dyes
 * carry their colour on DyeItem, so an item still has to be a dye to give a colour.
 */
@Mixin({Cat.class, Wolf.class})
public abstract class CollarDyeTagMixin {
    @WrapOperation(method = "mobInteract", constant = @Constant(classValue = DyeItem.class, ordinal = 0))
    private boolean vbp$collarDyeTag(Object item, Operation<Boolean> original, @Local(ordinal = 0) ItemStack stack) {
        boolean isDye = original.call(item);
        if (!isDye || !ParityConfig.NATIVE_MOB_DATA.get()) {
            return isDye;
        }
        return stack.is((Object) this instanceof Cat ? CollarTags.CAT_COLLAR_DYES : CollarTags.WOLF_COLLAR_DYES);
    }
}
