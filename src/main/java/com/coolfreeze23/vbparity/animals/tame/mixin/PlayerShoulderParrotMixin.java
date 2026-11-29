package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-TN-03: a shoulder parrot imitating a happy ghast is silent (native SoundEvents.EMPTY), instead of a null sound. */
@Mixin(Player.class)
public abstract class PlayerShoulderParrotMixin {
    @WrapWithCondition(
        method = "lambda$playShoulderEntityAmbientSound$1",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V")
    )
    private boolean vbp$silentImitation(Level level, Player player, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {
        return sound != null;
    }
}
