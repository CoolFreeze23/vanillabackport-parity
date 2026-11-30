package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.vui.sound.UiSounds;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** With native_ui_sounds off, interface sounds stay in MASTER, so the UI slider (which then does nothing) is left out. */
@Mixin(SoundOptionsScreen.class)
public abstract class SoundOptionsScreenUiMixin {
    @Inject(method = "getAllSoundOptionsExceptMaster", at = @At("RETURN"), cancellable = true)
    private void vbp$hideUiSlider(CallbackInfoReturnable<OptionInstance<?>[]> cir) {
        if (UiSounds.UI != null && !UiSounds.on()) {
            OptionInstance<?> ui = Minecraft.getInstance().options.getSoundSourceOptionInstance(UiSounds.UI);
            cir.setReturnValue(Arrays.stream(cir.getReturnValue()).filter(o -> o != ui).toArray(OptionInstance[]::new));
        }
    }
}
