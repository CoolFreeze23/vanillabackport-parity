package com.coolfreeze23.vbparity.fui.client;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;

/** Adds the native optional {@code stretch_inner} field (default false) to the 1.21.1 nine-slice codec. */
public final class NineSliceStretch {
    private NineSliceStretch() {
    }

    public static MapCodec<GuiSpriteScaling.NineSlice> wrap(MapCodec<GuiSpriteScaling.NineSlice> base) {
        return Codec.mapPair(base, Codec.BOOL.optionalFieldOf("stretch_inner", false)).xmap(NineSliceStretch::withFlag, NineSliceStretch::split);
    }

    private static GuiSpriteScaling.NineSlice withFlag(Pair<GuiSpriteScaling.NineSlice, Boolean> pair) {
        ((StretchInner) (Object) pair.getFirst()).vbp$setStretchInner(pair.getSecond());
        return pair.getFirst();
    }

    private static Pair<GuiSpriteScaling.NineSlice, Boolean> split(GuiSpriteScaling.NineSlice nineSlice) {
        return Pair.of(nineSlice, ((StretchInner) (Object) nineSlice).vbp$stretchInner());
    }
}
