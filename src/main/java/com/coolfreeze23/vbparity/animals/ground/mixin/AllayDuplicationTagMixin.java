package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-BE-15: the allay duplication item is the native #minecraft:duplicates_allays tag. */
@Mixin(Allay.class)
public abstract class AllayDuplicationTagMixin {
    @Unique
    private static final TagKey<Item> VBP_DUPLICATES_ALLAYS = TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("duplicates_allays"));

    @Inject(method = "isDuplicationItem", at = @At("HEAD"), cancellable = true)
    private void vbp$tag(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_MOB_DATA.get()) {
            cir.setReturnValue(stack.is(VBP_DUPLICATES_ALLAYS));
        }
    }
}
