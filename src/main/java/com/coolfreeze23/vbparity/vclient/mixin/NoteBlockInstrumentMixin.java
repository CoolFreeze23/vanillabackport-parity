package com.coolfreeze23.vbparity.vclient.mixin;

import com.coolfreeze23.vbparity.vclient.NativeBlockSounds;
import com.coolfreeze23.vbparity.vclient.VClientContent;
import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-15: the native {@code trumpet}, {@code trumpet_exposed}, {@code trumpet_oxidized} and {@code trumpet_weathered}
 * note-block instruments (base-block instruments, tunable). They are appended after the 1.21.1 constants (so every
 * existing ordinal stays the same) before {@code BlockStateProperties.NOTEBLOCK_INSTRUMENT} reads {@code values()}.
 * The sound holders are direct holders of the {@code block.note_block.trumpet*} events, so they work before the sound
 * registry is filled and are sent to clients by id like any other sound. A save with a trumpet note block loads as a
 * harp note block without the add-on (unknown property values fall back to the default).
 */
@Mixin(NoteBlockInstrument.class)
public abstract class NoteBlockInstrumentMixin {
    @Shadow
    @Final
    @Mutable
    private static NoteBlockInstrument[] $VALUES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void vbp$addTrumpets(CallbackInfo ci) {
        NoteBlockInstrument[] values = $VALUES;
        int n = values.length;
        NoteBlockInstrument trumpet = vbp$make("VBPARITY_TRUMPET", n, "trumpet", VClientContent.TRUMPET);
        NoteBlockInstrument exposed = vbp$make("VBPARITY_TRUMPET_EXPOSED", n + 1, "trumpet_exposed", VClientContent.TRUMPET_EXPOSED);
        NoteBlockInstrument oxidized = vbp$make("VBPARITY_TRUMPET_OXIDIZED", n + 2, "trumpet_oxidized", VClientContent.TRUMPET_OXIDIZED);
        NoteBlockInstrument weathered = vbp$make("VBPARITY_TRUMPET_WEATHERED", n + 3, "trumpet_weathered", VClientContent.TRUMPET_WEATHERED);
        NoteBlockInstrument[] grown = Arrays.copyOf(values, n + 4);
        grown[n] = trumpet;
        grown[n + 1] = exposed;
        grown[n + 2] = oxidized;
        grown[n + 3] = weathered;
        $VALUES = grown;
        NativeBlockSounds.setTrumpets(trumpet, exposed, weathered, oxidized);
    }

    @Unique
    private static NoteBlockInstrument vbp$make(String constant, int ordinal, String name, ResourceLocation sound) {
        Holder<SoundEvent> holder = Holder.direct(SoundEvent.createVariableRangeEvent(sound));
        return NoteBlockInstrumentAccessor.vbp$create(constant, ordinal, name, holder, NoteBlockInstrument.Type.BASE_BLOCK);
    }
}
