package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import java.util.function.Function;
import net.minecraft.util.StringRepresentable;

/** Native 26.2 {@code net.minecraft.util.TriState}, with its bool-or-"default" codec. */
public enum NTriState implements StringRepresentable {
    TRUE("true"),
    FALSE("false"),
    DEFAULT("default");

    public static final Codec<NTriState> CODEC = Codec.either(Codec.BOOL, StringRepresentable.fromEnum(NTriState::values))
            .xmap(either -> either.map(NTriState::from, Function.identity()), state -> switch (state) {
                case TRUE -> Either.left(true);
                case FALSE -> Either.left(false);
                case DEFAULT -> Either.right(state);
            });
    private final String name;

    NTriState(String name) {
        this.name = name;
    }

    public static NTriState from(boolean value) {
        return value ? TRUE : FALSE;
    }

    public boolean toBoolean(boolean defaultValue) {
        return switch (this) {
            case TRUE -> true;
            case FALSE -> false;
            default -> defaultValue;
        };
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
