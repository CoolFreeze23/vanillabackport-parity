package com.coolfreeze23.vbparity.mayhem.mixin;

import com.blackgear.vanillabackport.common.level.items.enchantment.effects.ApplyEntityImpulse;
import com.coolfreeze23.vbparity.mayhem.ImpulseContext;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TPHYS-CE02: native ApplyEntityImpulse gives every LivingEntity applyPostImpulseGraceTime(10); VB only reaches players
 * (which it still does, through Player's 1.21.1 field). Non-players get it on the ported LivingEntity context.
 */
@Mixin(ApplyEntityImpulse.class)
public abstract class ApplyEntityImpulseMixin {
    @Inject(method = "apply", at = @At("TAIL"))
    private void vbparity$graceForEveryMob(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 origin, CallbackInfo ci) {
        if (entity instanceof LivingEntity living && !(entity instanceof Player) && ParityConfig.NATIVE_LUNGE_GRACE.get()) {
            ((ImpulseContext) living).vbparity$applyPostImpulseGraceTime(10);
        }
    }
}
