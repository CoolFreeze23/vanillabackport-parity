package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HOS-B03: native {@code EnderDragon.knockback} ignores knockback while its phase is a sitting one (perched, landing scan, hovering...). */
@Mixin(LivingEntity.class)
public abstract class DragonKnockbackMixin {
    @Inject(method = "knockback(DDD)V", at = @At("HEAD"), cancellable = true)
    private void vbp$noKnockbackWhileSitting(double strength, double x, double z, CallbackInfo ci) {
        if ((Object) this instanceof EnderDragon dragon && dragon.getPhaseManager().getCurrentPhase().isSitting()
            && ParityConfig.NATIVE_DRAGON_PERCH_KNOCKBACK.get()) {
            ci.cancel();
        }
    }
}
