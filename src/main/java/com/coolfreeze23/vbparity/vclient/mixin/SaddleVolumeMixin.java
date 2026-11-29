package com.coolfreeze23.vbparity.vclient.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Strider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * CL-02 equip volumes. Native plays saddle and horse-armour equip sounds at volume 1.0 in code (LivingEntity.onEquipItem)
 * and halves them in sounds.json (entity.horse.saddle/armor, entity.pig.saddle, entity.strider.saddle, entity.camel.saddle:
 * 0.5); 1.21.1 halves them in code. While the native_sound_data pack (native sounds.json) is on, these call sites play at
 * 1.0 so the sound isn't halved twice. require = 0: another part of the add-on may replace a call with its own logic.
 * This one: pig and strider saddling (equipSaddle); also AbstractHorseSaddleVolumeMixin, HorseArmorVolumeMixin.
 */
@Mixin({Pig.class, Strider.class})
public abstract class SaddleVolumeMixin {
    @ModifyArg(method = "equipSaddle", require = 0,
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"),
        index = 4)
    private float vbp$nativeVolume(float volume) {
        return ParityConfig.NATIVE_SOUND_DATA.get() ? 1.0F : volume;
    }
}
