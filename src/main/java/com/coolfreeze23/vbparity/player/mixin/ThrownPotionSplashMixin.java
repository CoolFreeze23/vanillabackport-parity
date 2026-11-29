package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PotionScale;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-ME02: the current game's splash. The potion box is moved to the impact point and each target's distance is the gap
 * between that box and the target's box (inflated by the projectile margin {@code clamp((tickCount - 2) / 20, 0, 0.3)}),
 * scale {@code 1 - sqrt(gap) / 4}; there is no special case for the entity that was hit (touching boxes give 1.0). The
 * water splash, the lingering cloud and the break event also happen at the impact point (with the native throwable tick
 * on, the potion is already there).
 */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionSplashMixin extends ThrowableItemProjectile {
    protected ThrownPotionSplashMixin(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    @Inject(method = "onHit", at = @At("HEAD"))
    private void vbp$moveToImpact(HitResult result, CallbackInfo ci) {
        if (ParityConfig.NATIVE_SPLASH_POTIONS.get() && !ParityConfig.NATIVE_THROWABLE_TICK.get() && !this.level().isClientSide) {
            this.setPos(result.getLocation());
        }
    }

    @Inject(method = "applySplash", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSplash(Iterable<MobEffectInstance> effects, @Nullable Entity directHit, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_SPLASH_POTIONS.get()) {
            return;
        }
        ci.cancel();
        float durationScale = PotionScale.of(this.getItem());
        AABB potionBox = this.getBoundingBox();
        List<LivingEntity> list = this.level().getEntitiesOfClass(LivingEntity.class, potionBox.inflate(4.0, 2.0, 4.0));
        float margin = Math.max(0.0F, Math.min(0.3F, (this.tickCount - 2) / 20.0F));
        if (list.isEmpty()) {
            return;
        }
        Entity source = this.getEffectSource();
        for (LivingEntity living : list) {
            if (!living.isAffectedByPotions()) {
                continue;
            }
            double dist = boxDistanceSqr(potionBox, living.getBoundingBox().inflate(margin));
            if (dist >= 16.0) {
                continue;
            }
            double scale = 1.0 - Math.sqrt(dist) / 4.0;
            for (MobEffectInstance instance : effects) {
                Holder<MobEffect> effect = instance.getEffect();
                if (effect.value().isInstantenous()) {
                    effect.value().applyInstantenousEffect(this, this.getOwner(), living, instance.getAmplifier(), scale);
                } else {
                    int duration = instance.mapDuration(d -> (int) (scale * d * durationScale + 0.5));
                    MobEffectInstance scaled = new MobEffectInstance(effect, duration, instance.getAmplifier(), instance.isAmbient(), instance.isVisible());
                    if (!scaled.endsWithin(20)) {
                        living.addEffect(scaled, source);
                    }
                }
            }
        }
    }

    /** Native {@code AABB.distanceToSqr(AABB)}. */
    private static double boxDistanceSqr(AABB a, AABB b) {
        double dx = Math.max(Math.max(a.minX - b.maxX, b.minX - a.maxX), 0.0);
        double dy = Math.max(Math.max(a.minY - b.maxY, b.minY - a.maxY), 0.0);
        double dz = Math.max(Math.max(a.minZ - b.maxZ, b.minZ - a.maxZ), 0.0);
        return dx * dx + dy * dy + dz * dz;
    }
}
