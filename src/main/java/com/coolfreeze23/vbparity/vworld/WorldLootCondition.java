package com.coolfreeze23.vbparity.vworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/**
 * {@code vbparity:world_switch}: true while the named world switch is {@code on} (read when the loot is rolled, so it
 * draws no random numbers and a pool keeps the exact layout of whichever side is active).
 */
public record WorldLootCondition(String name, boolean on) implements LootItemCondition {
    public static final MapCodec<WorldLootCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        WorldSwitches.NAME_CODEC.fieldOf("switch").forGetter(WorldLootCondition::name),
        Codec.BOOL.optionalFieldOf("on", true).forGetter(WorldLootCondition::on)
    ).apply(i, WorldLootCondition::new));

    @Override
    public LootItemConditionType getType() {
        return WorldRegistry.LOOT_CONDITION;
    }

    @Override
    public boolean test(LootContext context) {
        return WorldSwitches.on(this.name) == this.on;
    }
}
