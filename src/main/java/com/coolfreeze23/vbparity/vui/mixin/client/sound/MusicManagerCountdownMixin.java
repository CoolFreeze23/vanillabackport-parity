package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.vui.sound.NativeSound;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native MusicManager.tick countdown: {@code currentMusic == null && !(screen instanceof LevelLoadingScreen)
 * && --nextSongDelay <= 0} (1.21.1: {@code nextSongDelay-- <= 0}, one tick later, and it also counts down and starts
 * music on the world loading screen). Done on the field read and write of that one expression.
 */
@Mixin(MusicManager.class)
public abstract class MusicManagerCountdownMixin {
    @Shadow @Final private Minecraft minecraft;

    @Unique
    private int vbp$delayBefore;
    @Unique
    private boolean vbp$loading;

    @WrapOperation(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/sounds/MusicManager;nextSongDelay:I", opcode = 180, ordinal = 2))
    private int vbp$preDecrementRead(MusicManager self, Operation<Integer> original) {
        int value = original.call(self);
        if (!NativeSound.on()) {
            return value;
        }
        this.vbp$delayBefore = value;
        this.vbp$loading = this.minecraft.screen instanceof LevelLoadingScreen;
        // The compared value: native compares the decremented delay; on the loading screen nothing starts.
        return this.vbp$loading ? Integer.MAX_VALUE : value - 1;
    }

    @WrapOperation(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/sounds/MusicManager;nextSongDelay:I", opcode = 181, ordinal = 4))
    private void vbp$preDecrementWrite(MusicManager self, int value, Operation<Void> original) {
        if (!NativeSound.on()) {
            original.call(self, value);
            return;
        }
        original.call(self, this.vbp$loading ? this.vbp$delayBefore : this.vbp$delayBefore - 1);
    }
}
