package com.coolfreeze23.vbparity.systems.component.type;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.UseAnim;

/** Native 26.2 {@code ItemUseAnimation} (ids and names), mapped onto 1.21.1's {@link UseAnim}. */
public enum NativeUseAnimation implements StringRepresentable {
    NONE(0, "none"),
    EAT(1, "eat"),
    DRINK(2, "drink"),
    BLOCK(3, "block"),
    BOW(4, "bow"),
    TRIDENT(5, "trident"),
    CROSSBOW(6, "crossbow"),
    SPYGLASS(7, "spyglass"),
    TOOT_HORN(8, "toot_horn"),
    BRUSH(9, "brush"),
    BUNDLE(10, "bundle"),
    SPEAR(11, "spear");

    private static final IntFunction<NativeUseAnimation> BY_ID = ByIdMap.continuous(NativeUseAnimation::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final Codec<NativeUseAnimation> CODEC = StringRepresentable.fromEnum(NativeUseAnimation::values);
    public static final StreamCodec<ByteBuf, NativeUseAnimation> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, NativeUseAnimation::id);
    private final int id;
    private final String name;

    NativeUseAnimation(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int id() {
        return this.id;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    /** The 1.21.1 animation. Native {@code trident} is 1.21.1's {@code SPEAR}; {@code bundle} and the kinetic {@code spear} have none here. */
    public UseAnim toUseAnim() {
        return switch (this) {
            case NONE, BUNDLE -> UseAnim.NONE;
            case EAT -> UseAnim.EAT;
            case DRINK -> UseAnim.DRINK;
            case BLOCK -> UseAnim.BLOCK;
            case BOW -> UseAnim.BOW;
            case TRIDENT -> UseAnim.SPEAR;
            case CROSSBOW -> UseAnim.CROSSBOW;
            case SPYGLASS -> UseAnim.SPYGLASS;
            case TOOT_HORN -> UseAnim.TOOT_HORN;
            case BRUSH -> UseAnim.BRUSH;
            case SPEAR -> spearAnim();
        };
    }

    private static UseAnim spearAnim() {
        for (UseAnim anim : UseAnim.values()) {
            if (anim.name().equals("REAL_SPEAR")) {
                return anim;
            }
        }
        return UseAnim.NONE;
    }

    public static NativeUseAnimation fromUseAnim(UseAnim anim) {
        return switch (anim) {
            case EAT -> EAT;
            case DRINK -> DRINK;
            case BLOCK -> BLOCK;
            case BOW -> BOW;
            case SPEAR -> TRIDENT;
            case CROSSBOW -> CROSSBOW;
            case SPYGLASS -> SPYGLASS;
            case TOOT_HORN -> TOOT_HORN;
            case BRUSH -> BRUSH;
            default -> anim.name().equals("REAL_SPEAR") ? SPEAR : NONE;
        };
    }
}
