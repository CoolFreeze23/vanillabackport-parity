package com.coolfreeze23.vbparity.animals.water;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.animal.Salmon;

/** PAS-GW-05: native 26.2 {@code Salmon.Variant} (NBT {@code type}: small, medium, large). */
public enum SalmonSize {
    SMALL("small", 0, 0.5F),
    MEDIUM("medium", 1, 1.0F),
    LARGE("large", 2, 1.5F);

    public static final String TAG = "type";

    private final String serializedName;
    private final int id;
    private final float scale;

    SalmonSize(String serializedName, int id, float scale) {
        this.serializedName = serializedName;
        this.id = id;
        this.scale = scale;
    }

    public String serializedName() {
        return this.serializedName;
    }

    public int id() {
        return this.id;
    }

    public float scale() {
        return this.scale;
    }

    public static boolean on() {
        return ParityConfig.NATIVE_SALMON_SIZES.get();
    }

    /** Native {@code ByIdMap.continuous(..., CLAMP)}. */
    public static SalmonSize byId(int id) {
        return values()[Math.max(0, Math.min(values().length - 1, id))];
    }

    /** Native {@code StringRepresentable.fromEnum} lookup; an unknown name falls back to the default (medium). */
    public static SalmonSize byName(String name) {
        for (SalmonSize size : values()) {
            if (size.serializedName.equals(name)) {
                return size;
            }
        }
        return MEDIUM;
    }

    /** Native weighted pick: small 30, medium 50, large 15, one {@code nextInt(95)}. */
    public static SalmonSize roll(int r) {
        if (r < 30) {
            return SMALL;
        }
        return r < 80 ? MEDIUM : LARGE;
    }

    /** Implemented by the Salmon mixin. */
    public interface Holder {
        SalmonSize vbp$getSize();

        void vbp$setSize(SalmonSize size);

        /** The size the client sees: the stored size while the switch is on, else medium. */
        SalmonSize vbp$renderSize();
    }

    public static SalmonSize of(Salmon salmon) {
        return ((Holder) salmon).vbp$getSize();
    }
}
