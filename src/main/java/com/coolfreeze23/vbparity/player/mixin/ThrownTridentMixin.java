package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.coolfreeze23.vbparity.player.TridentState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentTarget;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The current game's ThrownTrident.
 * <ul>
 *   <li>VP-TW10 (native_trident_return): after hitting an entity the trident is deflected (REVERSE: turned 170-190
 *   degrees, one nextFloat) and slowed to the same (-0.01, -0.1, -0.01) of its speed; (the mob-owner loyalty
 *   return is HOS-Z07, ThrownTridentMobReturnMixin on the undead area).</li>
 *   <li>VP-EN05 (native_ownerless_trident): with no owner, the trident's attacker-side post-attack enchantments
 *   (Channeling) still run, with no attacker (the native attackerless path).</li>
 * </ul>
 */
@Mixin(ThrownTrident.class)
public abstract class ThrownTridentMixin extends AbstractArrow implements TridentState {
    @Shadow
    private boolean dealtDamage;

    protected ThrownTridentMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ThrownTrident;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void vbp$reverseBounce(ThrownTrident self, Vec3 movement, Operation<Void> original, @Local(argsOnly = true) EntityHitResult hit) {
        if (!ParityConfig.NATIVE_TRIDENT_RETURN.get()) {
            original.call(self, movement);
            return;
        }
        this.deflect(ProjectileDeflection.REVERSE, hit.getEntity(), this.getOwner(), false);
        original.call(self, this.getDeltaMovement().multiply(0.02, 0.2, 0.02));
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffectsWithItemSource(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/item/ItemStack;)V"))
    private void vbp$attackerlessEffects(ServerLevel level, Entity victim, DamageSource source, ItemStack weapon, Operation<Void> original) {
        original.call(level, victim, source, weapon);
        if (weapon != null && !(source.getEntity() instanceof LivingEntity) && ParityConfig.NATIVE_OWNERLESS_TRIDENT.get()) {
            EnchantedItemInUse item = new EnchantedItemInUse(weapon, null, null, broken -> this.kill());
            EnchantmentHelper.runIterationOnItem(weapon, (enchantment, lvl) -> enchantment.value().doPostAttack(level, lvl, item, EnchantmentTarget.ATTACKER, victim, source));
        }
    }

    @Override
    public boolean vbp$dealtDamage() {
        return this.dealtDamage;
    }
}
