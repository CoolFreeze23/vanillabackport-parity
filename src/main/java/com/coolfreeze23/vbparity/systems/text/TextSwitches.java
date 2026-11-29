package com.coolfreeze23.vbparity.systems.text;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Switch reads that also work before the config is loaded (datafixers and codecs can run that early); then native (on). */
public final class TextSwitches {
    private TextSwitches() {
    }

    public static boolean snbt() {
        return read(ParityConfig.NATIVE_SNBT);
    }

    public static boolean text() {
        return read(ParityConfig.NATIVE_TEXT_COMPONENTS);
    }

    private static boolean read(ModConfigSpec.BooleanValue value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }
}
