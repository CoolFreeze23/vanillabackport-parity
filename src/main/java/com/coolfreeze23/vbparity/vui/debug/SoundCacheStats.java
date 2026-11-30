package com.coolfreeze23.vbparity.vui.debug;

import com.coolfreeze23.vbparity.vui.mixin.client.access.SoundBufferAccessor;
import com.coolfreeze23.vbparity.vui.mixin.client.access.SoundBufferLibraryAccessor;
import com.coolfreeze23.vbparity.vui.mixin.client.access.SoundEngineAccessor;
import com.coolfreeze23.vbparity.vui.mixin.client.access.SoundManagerAccessor;
import com.mojang.blaze3d.audio.SoundBuffer;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import org.lwjgl.openal.AL10;

/**
 * Native SoundBufferLibrary.enumerate + DebugOutput.Counter: the number of loaded static sound buffers and their size
 * in bytes. 1.21.1 frees a buffer's PCM data once OpenAL has it, so the size of an uploaded buffer is read back from
 * OpenAL (AL_SIZE), which is the same byte count native keeps.
 */
public final class SoundCacheStats {
    private SoundCacheStats() {
    }

    public static long[] count() {
        long[] result = new long[2];
        var engine = ((SoundManagerAccessor) Minecraft.getInstance().getSoundManager()).vbp$soundEngine();
        var library = ((SoundEngineAccessor) engine).vbp$soundBuffers();
        for (CompletableFuture<SoundBuffer> future : ((SoundBufferLibraryAccessor) library).vbp$cache().values()) {
            SoundBuffer buffer = future.getNow(null);
            if (buffer == null) {
                continue;
            }
            SoundBufferAccessor access = (SoundBufferAccessor) buffer;
            ByteBuffer data = access.vbp$data();
            long size;
            if (access.vbp$hasAlBuffer()) {
                size = AL10.alGetBufferi(access.vbp$alBuffer(), AL10.AL_SIZE);
            } else if (data != null) {
                size = data.limit();
            } else {
                continue;
            }
            result[0]++;
            result[1] += size;
        }
        return result;
    }
}
