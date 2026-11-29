package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.NativeDamage;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** WORLD-16: a player's smash attack with a mace deals mace_smash damage (native Player.attack, weapon.getDamageSource). */
@Mixin(Player.class)
public abstract class PlayerMaceSmashMixin {
    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/damagesource/DamageSources;playerAttack(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource vbp$maceSmash(DamageSource original) {
        Player self = (Player) (Object) this;
        return NativeDamage.attackSource(self, self.getWeaponItem(), original);
    }
}
