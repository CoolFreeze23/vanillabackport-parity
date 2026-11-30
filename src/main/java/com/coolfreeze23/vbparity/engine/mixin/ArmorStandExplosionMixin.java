package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.ExplosionRules;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * ENG-B01: native ArmorStand. {@code ignoreExplosion = shouldAffectBlocklikeEntities() ? invisible : true}, and with
 * mobGriefing off no damage caused by a mob hurts it ({@code hurtServer}, right after the isRemoved check).
 */
@Mixin(ArmorStand.class)
public abstract class ArmorStandExplosionMixin {
    @ModifyReturnValue(method = "ignoreExplosion", at = @At("RETURN"))
    private boolean vbp$blocklikeRule(boolean ignore, @Local(argsOnly = true) Explosion explosion) {
        ArmorStand self = (ArmorStand) (Object) this;
        if (!ignore && ParityConfig.on(ParityConfig.NATIVE_BLOCKLIKE_EXPLOSION_RULES) && !ExplosionRules.affectsBlocklike(explosion, self.level())) {
            return true;
        }
        return ignore;
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void vbp$mobGriefing(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ArmorStand self = (ArmorStand) (Object) this;
        if (!self.isRemoved() && self.level() instanceof ServerLevel level && ParityConfig.on(ParityConfig.NATIVE_BLOCKLIKE_EXPLOSION_RULES)
                && !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && source.getEntity() instanceof Mob) {
            cir.setReturnValue(false);
        }
    }
}
