package com.coolfreeze23.vbparity.vclient.mixin;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The enum constructor, for adding the native copper trumpets (CL-15). */
@Mixin(NoteBlockInstrument.class)
public interface NoteBlockInstrumentAccessor {
    @Invoker("<init>")
    static NoteBlockInstrument vbp$create(String constantName, int ordinal, String name, Holder<SoundEvent> soundEvent, NoteBlockInstrument.Type type) {
        throw new AssertionError();
    }
}
