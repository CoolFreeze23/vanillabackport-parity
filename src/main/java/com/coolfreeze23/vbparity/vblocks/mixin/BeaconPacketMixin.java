package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.NativeBeacon;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.BeaconMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Trace E-NEW-3: native handleSetBeaconPacket disconnects a player whose beacon update is refused. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class BeaconPacketMixin {
    @WrapOperation(method = "handleSetBeaconPacket", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/inventory/BeaconMenu;updateEffects(Ljava/util/Optional;Ljava/util/Optional;)V"))
    private void vbp$disconnectInvalid(BeaconMenu menu, Optional<Holder<MobEffect>> primary, Optional<Holder<MobEffect>> secondary, Operation<Void> original) {
        boolean accepted = NativeBeacon.wouldAccept(menu, primary, secondary);
        original.call(menu, primary, secondary);
        if (!accepted && ParityConfig.NATIVE_BEACON_VALIDATION.get()) {
            ((ServerGamePacketListenerImpl) (Object) this).disconnect(Component.translatable("multiplayer.disconnect.generic"));
        }
    }
}
