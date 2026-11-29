package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vworld.WorldSwitches;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * WORLD-05: native AbstractHorse.handleEating has a carrot branch (heal 3, age up 60, temper 3) after the red mushroom one.
 * The values are set where the 1.21.1 item chain ends, so the rest of the method (heal, age lock, temper, eating sound and
 * game event) runs unchanged, and VB's red-mushroom branch at HEAD stays first.
 */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseCarrotMixin {
    @Inject(method = "handleEating", at = @At(value = "INVOKE", target = "getHealth()F", ordinal = 0))
    private void vbp$carrot(Player player, ItemStack stack, CallbackInfoReturnable<Boolean> cir,
                            @Local(ordinal = 0) LocalFloatRef heal, @Local(ordinal = 0) LocalIntRef ageUp, @Local(ordinal = 1) LocalIntRef temper) {
        if (stack.is(Items.CARROT) && heal.get() == 0.0F && WorldSwitches.on(ParityConfig.NATIVE_HORSE_CARROTS)) {
            heal.set(3.0F);
            ageUp.set(60);
            temper.set(3);
        }
    }
}
