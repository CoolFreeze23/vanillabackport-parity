package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PotionScale;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-ME03, arrows: the current game's {@code Arrow.doPostHurtEffects} applies base and custom effects through
 * {@code forEachEffect} with the pickup item's duration scale (tipped arrow 0.125, plain arrow 1.0). Infinite base
 * effects stay infinite (1.21.1 made them 1 tick) and custom effects on a tipped arrow are scaled too.
 */
@Mixin(Arrow.class)
public abstract class ArrowPotionScaleMixin extends AbstractArrow {
    protected ArrowPotionScaleMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @Shadow
    private PotionContents getPotionContents() {
        throw new AssertionError();
    }

    @Inject(method = "doPostHurtEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/Arrow;getEffectSource()Lnet/minecraft/world/entity/Entity;"), cancellable = true)
    private void vbp$nativeEffects(LivingEntity living, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_POTION_DURATION_SCALE.get()) {
            return;
        }
        ci.cancel();
        Entity source = this.getEffectSource();
        float scale = PotionScale.of(this.getPickupItemStackOrigin());
        PotionScale.forEachEffect(this.getPotionContents(), effect -> living.addEffect(effect, source), scale);
    }
}
