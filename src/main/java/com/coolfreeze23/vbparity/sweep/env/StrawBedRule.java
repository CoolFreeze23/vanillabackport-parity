package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.level.Level;

/**
 * 26.3-pre-1 {@code BedRule} as used by {@code minecraft:gameplay/straw_bed_rule} (the straw bed is 26.3 content; 26.3
 * replaced 26.2's {@code explodes} with {@code destroy_on_use} / {@code destroy_on_leave}). The regular bed keeps the
 * 26.2 rule ({@link BedRule}).
 */
public record StrawBedRule(BedRule.Rule canSleep, BedRule.Rule canSetSpawn, boolean destroyOnUse, boolean destroyOnLeave,
                           Optional<Component> errorMessage) {
    public static final StrawBedRule CAN_SLEEP_WHEN_DARK = new StrawBedRule(BedRule.Rule.WHEN_DARK, BedRule.Rule.ALWAYS, false, false,
        Optional.of(Component.translatable("block.minecraft.bed.no_sleep")));
    public static final StrawBedRule DESTROY_ON_USE = new StrawBedRule(BedRule.Rule.NEVER, BedRule.Rule.NEVER, true, false, Optional.empty());
    public static final StrawBedRule DESTROY_ON_LEAVE = new StrawBedRule(BedRule.Rule.WHEN_DARK, BedRule.Rule.NEVER, false, true,
        Optional.of(Component.translatable("block.minecraft.bed.no_sleep")));
    public static final Codec<StrawBedRule> CODEC = RecordCodecBuilder.create(i -> i.group(
        BedRule.Rule.CODEC.fieldOf("can_sleep").forGetter(StrawBedRule::canSleep),
        BedRule.Rule.CODEC.fieldOf("can_set_spawn").forGetter(StrawBedRule::canSetSpawn),
        Codec.BOOL.optionalFieldOf("destroy_on_use", false).forGetter(StrawBedRule::destroyOnUse),
        Codec.BOOL.optionalFieldOf("destroy_on_leave", false).forGetter(StrawBedRule::destroyOnLeave),
        ComponentSerialization.CODEC.optionalFieldOf("error_message").forGetter(StrawBedRule::errorMessage)
    ).apply(i, StrawBedRule::new));

    public boolean canSleep(Level level) {
        return this.canSleep.test(level);
    }

    public boolean canSetSpawn(Level level) {
        return this.canSetSpawn.test(level);
    }

    /** The sleeping part as the 26.2 rule the ServerPlayer bed hooks read (a straw bed never explodes). */
    public BedRule asSleepRule() {
        return new BedRule(this.canSleep, this.canSetSpawn, false, this.errorMessage);
    }
}
