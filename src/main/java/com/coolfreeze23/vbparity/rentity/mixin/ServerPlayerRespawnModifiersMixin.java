package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-S03: native ServerPlayer.restoreFrom with restoreAll (leaving the End through the exit portal) copies the old
 * player's permanent attribute modifiers (AttributeMap.assignPermanentModifiers) before restoring its health.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRespawnModifiersMixin {
    @Inject(method = "restoreFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setHealth(F)V", ordinal = 1))
    private void vbp$keepPermanentModifiers(ServerPlayer that, boolean keepEverything, CallbackInfo ci) {
        if (!REntity.on(ParityConfig.NATIVE_RESPAWN_KEEPS_MODIFIERS)) {
            return;
        }
        ServerPlayer self = (ServerPlayer) (Object) this;
        for (AttributeInstance old : ((AttributeMapAccessor) that.getAttributes()).vbp$rentity$attributes().values()) {
            AttributeInstance instance = self.getAttributes().getInstance(old.getAttribute());
            if (instance == null) {
                continue;
            }
            for (AttributeModifier modifier : new ArrayList<>(((AttributeInstanceAccessor) old).vbp$rentity$permanentModifiers().values())) {
                if (!instance.hasModifier(modifier.id())) {
                    instance.addPermanentModifier(modifier);
                }
            }
        }
    }
}
