package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

/** Native 26.2 {@code BedRule} (value of {@code minecraft:gameplay/bed_rule}). */
public record BedRule(Rule canSleep, Rule canSetSpawn, boolean explodes, Optional<Component> errorMessage) {
    public static final BedRule CAN_SLEEP_WHEN_DARK = new BedRule(Rule.WHEN_DARK, Rule.ALWAYS, false,
            Optional.of(Component.translatable("block.minecraft.bed.no_sleep")));
    public static final BedRule EXPLODES = new BedRule(Rule.NEVER, Rule.NEVER, true, Optional.empty());
    public static final Codec<BedRule> CODEC = RecordCodecBuilder.create(i -> i.group(
            Rule.CODEC.fieldOf("can_sleep").forGetter(BedRule::canSleep),
            Rule.CODEC.fieldOf("can_set_spawn").forGetter(BedRule::canSetSpawn),
            Codec.BOOL.optionalFieldOf("explodes", false).forGetter(BedRule::explodes),
            ComponentSerialization.CODEC.optionalFieldOf("error_message").forGetter(BedRule::errorMessage)
    ).apply(i, BedRule::new));

    public boolean canSleep(Level level) {
        return this.canSleep.test(level);
    }

    public boolean canSetSpawn(Level level) {
        return this.canSetSpawn.test(level);
    }

    public enum Rule implements StringRepresentable {
        ALWAYS("always"),
        WHEN_DARK("when_dark"),
        NEVER("never");

        public static final Codec<Rule> CODEC = StringRepresentable.fromEnum(Rule::values);
        private final String name;

        Rule(String name) {
            this.name = name;
        }

        /** Native: WHEN_DARK is {@code level.isDarkOutside()} (1.21.1 {@code isNight()}, the same skyDarken test). */
        public boolean test(Level level) {
            return switch (this) {
                case ALWAYS -> true;
                case WHEN_DARK -> level.isNight();
                case NEVER -> false;
            };
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }
}
