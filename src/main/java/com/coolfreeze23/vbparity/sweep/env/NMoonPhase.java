package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** Native 26.2 {@code net.minecraft.world.level.MoonPhase}; the index is the 1.21.1 moon phase number. */
public enum NMoonPhase implements StringRepresentable {
    FULL_MOON(0, "full_moon"),
    WANING_GIBBOUS(1, "waning_gibbous"),
    THIRD_QUARTER(2, "third_quarter"),
    WANING_CRESCENT(3, "waning_crescent"),
    NEW_MOON(4, "new_moon"),
    WAXING_CRESCENT(5, "waxing_crescent"),
    FIRST_QUARTER(6, "first_quarter"),
    WAXING_GIBBOUS(7, "waxing_gibbous");

    public static final Codec<NMoonPhase> CODEC = StringRepresentable.fromEnum(NMoonPhase::values);
    public static final int COUNT = values().length;
    public static final int PHASE_LENGTH = 24000;
    private final int index;
    private final String name;

    NMoonPhase(int index, String name) {
        this.index = index;
        this.name = name;
    }

    public int index() {
        return this.index;
    }

    public int startTick() {
        return this.index * PHASE_LENGTH;
    }

    public static NMoonPhase byIndex(int index) {
        return values()[Math.floorMod(index, COUNT)];
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
