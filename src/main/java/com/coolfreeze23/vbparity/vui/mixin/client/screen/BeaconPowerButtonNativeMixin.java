package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import java.util.Objects;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native BeaconPowerButton.onPress: choosing a different primary power clears a secondary power that doesn't match it. */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.BeaconScreen$BeaconPowerButton")
public abstract class BeaconPowerButtonNativeMixin {
    @Shadow @Final private boolean isPrimary;
    @Shadow private Holder<MobEffect> effect;
    @Shadow @Final BeaconScreen this$0;

    @Inject(method = "onPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/BeaconScreen;updateButtons()V"))
    private void vbp$clearSecondary(CallbackInfo ci) {
        if (NativeScreens.on() && this.isPrimary) {
            BeaconScreenAccessor screen = (BeaconScreenAccessor) this.this$0;
            if (!Objects.equals(screen.vbp$secondary(), this.effect)) {
                screen.vbp$setSecondary(null);
            }
        }
    }
}
