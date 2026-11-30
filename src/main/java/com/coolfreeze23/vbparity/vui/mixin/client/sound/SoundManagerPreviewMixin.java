package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.vui.sound.SoundPreviews;
import com.coolfreeze23.vbparity.vui.sound.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native Options sound slider callback: {@code if (minecraft.level == null) SoundPreviewHandler.preview(...)}. */
@Mixin(SoundManager.class)
public abstract class SoundManagerPreviewMixin {
    @Inject(method = "updateSourceVolume", at = @At("TAIL"))
    private void vbp$preview(SoundSource category, float volume, CallbackInfo ci) {
        if (UiSounds.on() && Minecraft.getInstance().level == null) {
            SoundPreviews.preview((SoundManager) (Object) this, category, volume);
        }
    }
}
