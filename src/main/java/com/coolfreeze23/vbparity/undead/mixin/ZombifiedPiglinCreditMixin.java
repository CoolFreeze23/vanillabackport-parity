package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-Z01: 1.21.1 ZombifiedPiglin.customServerAiStep writes {@code lastHurtByPlayerTime = tickCount} every tick while
 * angry, so an angry zombified piglin killed by anything (magma, fall, lava, cramming) drops player-kill XP and loot.
 * Native has no such write; only real player (or tame wolf) damage gives the 100-tick credit. The second isAngry()
 * call of the method is the one guarding that write (the first picks the attack speed modifier).
 */
@Mixin(ZombifiedPiglin.class)
public abstract class ZombifiedPiglinCreditMixin {
    @WrapOperation(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/ZombifiedPiglin;isAngry()Z", ordinal = 1))
    private boolean vbp$noAngerCredit(ZombifiedPiglin self, Operation<Boolean> original) {
        return !UndeadParity.on(ParityConfig.NATIVE_ANGER_KILL_CREDIT) && original.call(self);
    }
}
