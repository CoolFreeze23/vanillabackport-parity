package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.LavaSound;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-HX13 (native_item_lava_sound): an item burning in lava sizzles only every 10th tick or on the hit that destroys it
 * (1.21.1: on every hit). Entity.playSound already skips silent entities, as natively.
 */
@Mixin(Entity.class)
public abstract class EntityLavaSoundMixin {
    @WrapWithCondition(method = "lavaHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
    private boolean vbp$itemLavaSound(Entity self, SoundEvent sound, float volume, float pitch) {
        return !(self instanceof LavaSound item && ParityConfig.NATIVE_ITEM_LAVA_SOUND.get() && !item.vbp$shouldPlayLavaHurtSound());
    }
}
