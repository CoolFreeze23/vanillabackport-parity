package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.ChargedCreeperHeads;
import com.coolfreeze23.vbparity.hostile.CreeperHeadsAccess;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-C13: native {@code Creeper.killedEntity}. 1.21.1's Creeper doesn't override {@code killedEntity}, so the hook is
 * on {@code Entity}. The damage source comes from the {@code die} call in progress ({@link LivingEntityDieMixin}).
 */
@Mixin(Entity.class)
public abstract class EntityKilledEntityMixin {
    @Inject(method = "killedEntity", at = @At("HEAD"))
    private void vbp$chargedCreeperHead(ServerLevel level, LivingEntity victim, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof CreeperHeadsAccess creeper && ParityConfig.NATIVE_CHARGED_CREEPER_LOOT.get()) {
            DamageSource source = ChargedCreeperHeads.dyingSource;
            if (source != null) {
                creeper.vbp$dropChargedHead(level, victim, source);
            }
        }
    }
}
