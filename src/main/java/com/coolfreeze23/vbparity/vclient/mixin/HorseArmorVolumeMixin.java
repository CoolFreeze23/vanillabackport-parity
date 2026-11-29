package com.coolfreeze23.vbparity.vclient.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.animal.horse.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** CL-02: see the note below; horse armour (Horse.containerChanged). */
@Mixin(Horse.class)
public abstract class HorseArmorVolumeMixin {
    @ModifyArg(method = "containerChanged", require = 0,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/horse/Horse;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"), index = 1)
    private float vbp$nativeVolume(float volume) {
        return ParityConfig.NATIVE_SOUND_DATA.get() ? 1.0F : volume;
    }
}
