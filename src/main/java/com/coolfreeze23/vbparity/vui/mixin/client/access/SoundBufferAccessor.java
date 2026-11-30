package com.coolfreeze23.vbparity.vui.mixin.client.access;

import com.mojang.blaze3d.audio.SoundBuffer;
import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundBuffer.class)
public interface SoundBufferAccessor {
    @Accessor("data")
    ByteBuffer vbp$data();

    @Accessor("hasAlBuffer")
    boolean vbp$hasAlBuffer();

    @Accessor("alBuffer")
    int vbp$alBuffer();
}
