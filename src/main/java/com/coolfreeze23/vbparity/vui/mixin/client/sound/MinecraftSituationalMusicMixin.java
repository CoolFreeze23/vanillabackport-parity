package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.vui.sound.NativeSound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.sounds.Music;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native music selection (NativeSound.situationalMusic); screens with their own music keep it. */
@Mixin(Minecraft.class)
public abstract class MinecraftSituationalMusicMixin {
    @Shadow public Screen screen;

    @Inject(method = "getSituationalMusic", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeMusic(CallbackInfoReturnable<Music> cir) {
        Minecraft mc = (Minecraft) (Object) this;
        if (!NativeSound.on() || mc.player == null || this.screen != null && this.screen.getBackgroundMusic() != null) {
            return;
        }
        cir.setReturnValue(NativeSound.situationalMusic(mc));
    }
}
