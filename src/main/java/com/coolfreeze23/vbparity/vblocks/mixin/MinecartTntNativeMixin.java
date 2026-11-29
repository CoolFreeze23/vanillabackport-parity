package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace M-NEW-2 / M-NEW-3: native MinecartTNT.
 * <ul>
 * <li>A cart primed by damage keeps an ignition source (damageSources().explosion(cart, attacker)); its fuse,
 * collision and fall explosions use it, so they are credited to the attacker.</li>
 * <li>damageSourceIgnitesTnt: when the direct entity is a projectile, only a burning projectile ignites
 * (a wither skull's explosion no longer does).</li>
 * </ul>
 */
@Mixin(MinecartTNT.class)
public abstract class MinecartTntNativeMixin {
    @Unique
    @Nullable
    private DamageSource vbp$ignitionSource;

    @Shadow
    public abstract boolean isPrimed();

    @Shadow
    protected abstract void explode(@Nullable DamageSource damageSource, double radiusModifier);

    @Inject(method = "destroy(Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/vehicle/MinecartTNT;primeFuse()V", shift = At.Shift.AFTER))
    private void vbp$rememberIgnition(DamageSource source, CallbackInfo ci) {
        MinecartTNT self = (MinecartTNT) (Object) this;
        if (ParityConfig.NATIVE_TNT_MINECART.get() && !self.level().isClientSide && this.isPrimed() && this.vbp$ignitionSource == null) {
            this.vbp$ignitionSource = self.damageSources().explosion(self, source.getEntity());
        }
    }

    @Redirect(method = {"tick", "causeFallDamage"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/MinecartTNT;explode(D)V"))
    private void vbp$explodeWithIgnition(MinecartTNT cart, double radiusModifier) {
        this.explode(ParityConfig.NATIVE_TNT_MINECART.get() ? this.vbp$ignitionSource : null, radiusModifier);
    }

    @Inject(method = "damageSourceIgnitesTnt", at = @At("HEAD"), cancellable = true)
    private static void vbp$burningProjectilesOnly(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_TNT_MINECART.get() && source.getDirectEntity() instanceof Projectile projectile) {
            cir.setReturnValue(projectile.isOnFire());
        }
    }
}
