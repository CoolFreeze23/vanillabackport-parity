package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.ExplosionRules;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * ENG-B01: native BlockAttachedEntity (paintings, item frames, leash knots). An explosion whose direct source is in water,
 * or that does not affect block-like entities, is ignored; with mobGriefing off no damage caused by a mob breaks it
 * ({@code hurtServer}, after the invulnerability check). Item frames reach this through {@code super.hurt}, so a mob's hit
 * still pops a framed item, as natively.
 */
@Mixin(BlockAttachedEntity.class)
public abstract class BlockAttachedEntityExplosionMixin extends Entity {
    protected BlockAttachedEntityExplosionMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        if (ParityConfig.on(ParityConfig.NATIVE_BLOCKLIKE_EXPLOSION_RULES)) {
            Entity direct = explosion.getDirectSourceEntity();
            if (direct != null && direct.isInWater()) {
                return true;
            }
            if (!ExplosionRules.affectsBlocklike(explosion, this.level())) {
                return true;
            }
        }
        return super.ignoreExplosion(explosion);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void vbp$mobGriefing(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (this.level() instanceof ServerLevel level && ParityConfig.on(ParityConfig.NATIVE_BLOCKLIKE_EXPLOSION_RULES)
                && !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && source.getEntity() instanceof Mob) {
            cir.setReturnValue(false);
        }
    }
}
