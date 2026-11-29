package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.NativeBeacon;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.BeaconMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Trace E-NEW-3: native BeaconMenu.updateEffects refuses (keeps the payment, changes nothing) unless
 * BeaconBlockEntity.validateEffects accepts the pair for the pyramid's levels; the packet handler then disconnects
 * the sender ({@link BeaconPacketMixin}).
 */
@Mixin(BeaconMenu.class)
public abstract class BeaconValidationMixin {
    @Inject(method = "updateEffects", at = @At("HEAD"), cancellable = true)
    private void vbp$validate(Optional<Holder<MobEffect>> primary, Optional<Holder<MobEffect>> secondary, CallbackInfo ci) {
        BeaconMenu self = (BeaconMenu) (Object) this;
        if (ParityConfig.NATIVE_BEACON_VALIDATION.get() && self.hasPayment()
            && !NativeBeacon.validateEffects(primary.orElse(null), secondary.orElse(null), self.getLevels())) {
            ci.cancel();
        }
    }
}
