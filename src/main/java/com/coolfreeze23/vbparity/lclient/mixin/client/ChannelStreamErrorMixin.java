package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.LClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Channel;
import java.io.IOException;
import java.nio.ByteBuffer;
import net.minecraft.client.sounds.AudioStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native 26.2 JOrbisAudioStream reports a corrupt Ogg page as an IOException, which Channel.pumpBuffers catches (the
 * stream plays what was decoded). 1.21.1 throws an IllegalStateException that escapes the channel tick, so the sound
 * never starts and the remaining streams of that tick are not refilled (switch native_sound_engine).
 */
@Mixin(Channel.class)
public abstract class ChannelStreamErrorMixin {
    @WrapOperation(method = "pumpBuffers", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/AudioStream;read(I)Ljava/nio/ByteBuffer;"))
    private ByteBuffer vbp$corruptStreamIsIoError(AudioStream stream, int size, Operation<ByteBuffer> original) throws IOException {
        try {
            return original.call(stream, size);
        } catch (IllegalStateException e) {
            if (LClient.soundEngine()) {
                throw new IOException(e.getMessage(), e);
            }
            throw e;
        }
    }
}
