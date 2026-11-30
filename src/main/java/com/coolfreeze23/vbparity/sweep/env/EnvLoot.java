package com.coolfreeze23.vbparity.sweep.env;

import com.coolfreeze23.vbparity.VBParity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.level.storage.loot.providers.number.LootNumberProviderType;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * The native environment-attribute loot types: predicate {@code minecraft:environment_attribute_check} and number
 * provider {@code minecraft:environment_attribute}, each registered only if no other mod holds the id. Values are read as
 * native {@code EnvironmentAttributeReader.getValue(context, attribute)}: positional attributes at the context origin,
 * others as the dimension value. With the attribute system switched off they read the attribute's default.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class EnvLoot {
    public static final ResourceLocation CHECK_ID = ResourceLocation.withDefaultNamespace("environment_attribute_check");
    public static final ResourceLocation VALUE_ID = ResourceLocation.withDefaultNamespace("environment_attribute");
    public static final LootItemConditionType CHECK_TYPE = new LootItemConditionType(Check.MAP_CODEC);
    public static final LootNumberProviderType VALUE_TYPE = new LootNumberProviderType(Value.MAP_CODEC);

    private EnvLoot() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onRegister(RegisterEvent event) {
        event.register(Registries.LOOT_CONDITION_TYPE, helper -> {
            if (!BuiltInRegistries.LOOT_CONDITION_TYPE.containsKey(CHECK_ID)) {
                helper.register(CHECK_ID, CHECK_TYPE);
            }
        });
        event.register(Registries.LOOT_NUMBER_PROVIDER_TYPE, helper -> {
            if (!BuiltInRegistries.LOOT_NUMBER_PROVIDER_TYPE.containsKey(VALUE_ID)) {
                helper.register(VALUE_ID, VALUE_TYPE);
            }
        });
    }

    /** Native EnvironmentAttributeReader.getValue(LootContext, attribute). */
    static <V> V read(LootContext context, EnvAttribute<V> attribute) {
        ServerLevel level = context.getLevel();
        EnvSystem system = EnvRuntime.system(level);
        if (system == null) {
            return attribute.defaultValue();
        }
        return attribute.isPositional()
                ? system.getValue(attribute, context.getParam(LootContextParams.ORIGIN))
                : system.getDimensionValue(attribute);
    }

    /** Native {@code EnvironmentAttributeCheck}. */
    public record Check<V>(EnvAttribute<V> attribute, V value) implements LootItemCondition {
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static final MapCodec<Check<?>> MAP_CODEC = (MapCodec) EnvAttributes.CODEC.dispatchMap("attribute", c -> ((Check<?>) c).attribute(),
                attribute -> createCodec((EnvAttribute) attribute));

        private static <V> MapCodec<Check<V>> createCodec(EnvAttribute<V> attribute) {
            return attribute.valueCodec().fieldOf("value").xmap(value -> new Check<>(attribute, value), Check::value);
        }

        @Override
        public LootItemConditionType getType() {
            return CHECK_TYPE;
        }

        @Override
        public Set<LootContextParam<?>> getReferencedContextParams() {
            return this.attribute.isPositional() ? Set.of(LootContextParams.ORIGIN) : Set.of();
        }

        @Override
        public boolean test(LootContext context) {
            return this.value.equals(read(context, this.attribute));
        }
    }

    /** Native {@code EnvironmentAttributeValue}. */
    public record Value(EnvAttribute<?> attribute) implements NumberProvider {
        private static final Codec<EnvAttribute<?>> ATTRIBUTE_CODEC = EnvAttributes.CODEC.validate(attribute ->
                attribute.type().toFloat() == null ? DataResult.error(() -> attribute + " cannot be converted to a number") : DataResult.success(attribute));
        public static final MapCodec<Value> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ATTRIBUTE_CODEC.fieldOf("attribute").forGetter(Value::attribute)
        ).apply(i, Value::new));

        @Override
        public float getFloat(LootContext context) {
            return asFloat(context, this.attribute);
        }

        private static <V> float asFloat(LootContext context, EnvAttribute<V> attribute) {
            return attribute.type().toFloat(read(context, attribute));
        }

        @Override
        public LootNumberProviderType getType() {
            return VALUE_TYPE;
        }

        @Override
        public Set<LootContextParam<?>> getReferencedContextParams() {
            return this.attribute.isPositional() ? Set.of(LootContextParams.ORIGIN) : Set.of();
        }
    }
}
