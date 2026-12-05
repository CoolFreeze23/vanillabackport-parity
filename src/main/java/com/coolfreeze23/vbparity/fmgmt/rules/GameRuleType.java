package com.coolfreeze23.vbparity.fmgmt.rules;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** The current game's {@code GameRuleType}. */
public enum GameRuleType implements StringRepresentable {
    INT("integer"),
    BOOL("boolean");

    public static final Codec<GameRuleType> CODEC = StringRepresentable.fromEnum(GameRuleType::values);
    private final String name;

    GameRuleType(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
