package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.animals.tame.CollarTags;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.function.Predicate;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-TN-14: what pandas pick up and eat from the ground is the native #panda_eats_from_ground tag. */
@Mixin(Panda.class)
public abstract class PandaGroundFoodMixin {
    @Shadow
    @Final
    @Mutable
    static Predicate<ItemEntity> PANDA_ITEMS;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void vbp$groundFoodTag(CallbackInfo ci) {
        Predicate<ItemEntity> vanilla = PANDA_ITEMS;
        PANDA_ITEMS = item -> ParityConfig.NATIVE_MOB_DATA.get()
                ? item.getItem().is(CollarTags.PANDA_EATS_FROM_GROUND) && item.isAlive() && !item.hasPickUpDelay()
                : vanilla.test(item);
    }

    @Inject(method = "isFoodOrCake", at = @At("HEAD"), cancellable = true)
    private void vbp$foodOrCakeTag(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_MOB_DATA.get()) {
            cir.setReturnValue(stack.is(CollarTags.PANDA_EATS_FROM_GROUND));
        }
    }
}
