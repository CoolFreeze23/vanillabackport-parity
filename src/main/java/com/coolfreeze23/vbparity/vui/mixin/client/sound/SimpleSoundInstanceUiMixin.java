package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.vui.sound.UiSounds;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Native SimpleSoundInstance.forUI plays in SoundSource.UI (1.21.1: MASTER). */
@Mixin(SimpleSoundInstance.class)
public abstract class SimpleSoundInstanceUiMixin {
    @ModifyArg(method = "forUI(Lnet/minecraft/sounds/SoundEvent;FF)Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;<init>(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/sounds/SoundSource;FFLnet/minecraft/util/RandomSource;ZILnet/minecraft/client/resources/sounds/SoundInstance$Attenuation;DDDZ)V"),
        index = 1)
    private static SoundSource vbp$uiCategory(SoundSource source) {
        return UiSounds.on() ? UiSounds.UI : source;
    }
}
