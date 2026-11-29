package com.coolfreeze23.vbparity.vworld;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.neoforged.neoforge.common.conditions.ICondition;

/** {@code vbparity:world_config}: a data file (recipe, advancement) that exists only while the named world switch is on. */
public record WorldDataCondition(String name) implements ICondition {
    public static final MapCodec<WorldDataCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        WorldSwitches.NAME_CODEC.fieldOf("switch").forGetter(WorldDataCondition::name)
    ).apply(i, WorldDataCondition::new));

    @Override
    public boolean test(IContext context) {
        return WorldSwitches.on(this.name);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
