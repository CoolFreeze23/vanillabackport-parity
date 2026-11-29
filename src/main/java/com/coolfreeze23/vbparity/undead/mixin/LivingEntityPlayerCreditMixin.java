package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-Z01: in 1.21.1 the only callers of setLastHurtByPlayer(Player) are ZombifiedPiglin.setTarget (any player target,
 * also through alertOthers) and NeutralMob.readPersistentAngerSaveData (a reloaded mob angry at a player). Both set
 * lastHurtByPlayerTime to the mob's whole age, a permanent player-kill credit. Native credits only real player or tame
 * wolf damage (resolvePlayerResponsibleForDamage, which 1.21.1's hurt writes to the fields directly), so the setter is a
 * no-op for neutral mobs.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPlayerCreditMixin {
    @Inject(method = "setLastHurtByPlayer", at = @At("HEAD"), cancellable = true)
    private void vbp$noTargetCredit(Player player, CallbackInfo ci) {
        if ((Object) this instanceof NeutralMob && UndeadParity.on(ParityConfig.NATIVE_ANGER_KILL_CREDIT)) {
            ci.cancel();
        }
    }
}
