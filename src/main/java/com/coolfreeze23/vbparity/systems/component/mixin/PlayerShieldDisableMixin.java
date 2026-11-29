package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeBlocking;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.BlocksAttacks;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Weapon;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native {@code Player.blockUsingItem}: the attacker's {@code weapon.disable_blocking_for_seconds} (5 for 1.21.1 axes)
 * times the blocking item's {@code disable_cooldown_scale} disables it. Plain 1.21.1 shields hit by 1.21.1 weapons keep
 * the 1.21.1 code.
 */
@Mixin(Player.class)
public abstract class PlayerShieldDisableMixin {
    @WrapOperation(method = "blockUsingShield",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canDisableShield()Z"))
    private boolean vbp$nativeDisable(LivingEntity attacker, Operation<Boolean> original) {
        Player self = (Player) (Object) this;
        ItemStack use = self.getUseItem();
        BlocksAttacks blocks = NativeBlocking.of(use);
        Weapon weapon = NativeComponents.get(attacker.getMainHandItem(), NativeComponents.WEAPON);
        if (blocks == null && weapon == null) {
            return original.call(attacker);
        }
        float seconds = weapon != null ? weapon.disableBlockingForSeconds() : (original.call(attacker) ? 5.0F : 0.0F);
        if (seconds > 0.0F && self.level() instanceof ServerLevel level) {
            if (blocks != null) {
                blocks.disable(level, self, seconds, use);
            } else {
                self.getCooldowns().addCooldown(use.getItem(), Math.round(seconds * 20.0F));
                self.stopUsingItem();
                level.broadcastEntityEvent(self, (byte) 30);
            }
        }
        return false;
    }
}
