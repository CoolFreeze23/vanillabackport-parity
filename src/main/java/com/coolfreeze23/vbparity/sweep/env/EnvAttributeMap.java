package com.coolfreeze23.vbparity.sweep.env;

import com.google.common.collect.Maps;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import com.coolfreeze23.vbparity.sweep.env.modifier.AttributeModifier;
import org.jetbrains.annotations.Nullable;

public final class EnvAttributeMap {
   public static final EnvAttributeMap EMPTY = new EnvAttributeMap(Map.of());
   public static final Codec<EnvAttributeMap> CODEC = Codec.lazyInitialized(
      () -> Codec.dispatchedMap(EnvAttributes.CODEC, Util.memoize(EnvAttributeMap.Entry::createCodec))
         .xmap(map -> new EnvAttributeMap((Map) map), v -> (Map) v.entries)
   );
   public static final Codec<EnvAttributeMap> NETWORK_CODEC = CODEC.xmap(
      EnvAttributeMap::filterSyncable, EnvAttributeMap::filterSyncable
   );
   public static final Codec<EnvAttributeMap> CODEC_ONLY_POSITIONAL = CODEC.validate(
      map -> {
         List<EnvAttribute<?>> illegalAttributes = map.keySet().stream().filter(attribute -> !attribute.isPositional()).toList();
         return !illegalAttributes.isEmpty()
            ? DataResult.error(() -> "The following attributes cannot be positional: " + illegalAttributes)
            : DataResult.success(map);
      }
   );
   private final Map<EnvAttribute<?>, EnvAttributeMap.Entry<?, ?>> entries;

   private static EnvAttributeMap filterSyncable(final EnvAttributeMap attributes) {
      return new EnvAttributeMap(Map.copyOf(Maps.filterKeys(attributes.entries, EnvAttribute::isSyncable)));
   }

   private EnvAttributeMap(final Map<EnvAttribute<?>, EnvAttributeMap.Entry<?, ?>> entries) {
      this.entries = entries;
   }

   public static EnvAttributeMap.Builder builder() {
      return new EnvAttributeMap.Builder();
   }

   @Nullable
   public <Value> EnvAttributeMap.Entry<Value, ?> get(final EnvAttribute<Value> attribute) {
      return (EnvAttributeMap.Entry<Value, ?>)this.entries.get(attribute);
   }

   public <Value> Value applyModifier(final EnvAttribute<Value> attribute, final Value baseValue) {
      EnvAttributeMap.Entry<Value, ?> entry = this.get(attribute);
      return entry != null ? entry.applyModifier(baseValue) : baseValue;
   }

   public boolean contains(final EnvAttribute<?> attribute) {
      return this.entries.containsKey(attribute);
   }

   public Set<EnvAttribute<?>> keySet() {
      return this.entries.keySet();
   }

   @Override
   public boolean equals(final Object obj) {
      return obj == this ? true : obj instanceof EnvAttributeMap attributes && this.entries.equals(attributes.entries);
   }

   @Override
   public int hashCode() {
      return this.entries.hashCode();
   }

   @Override
   public String toString() {
      return this.entries.toString();
   }

   public static class Builder {
      private final Map<EnvAttribute<?>, EnvAttributeMap.Entry<?, ?>> entries = new HashMap<>();

      private Builder() {
      }

      public EnvAttributeMap.Builder putAll(final EnvAttributeMap map) {
         this.entries.putAll(map.entries);
         return this;
      }

      public <Value, Parameter> EnvAttributeMap.Builder modify(
         final EnvAttribute<Value> attribute, final AttributeModifier<Value, Parameter> modifier, final Parameter value
      ) {
         attribute.type().checkAllowedModifier(modifier);
         this.entries.put(attribute, new EnvAttributeMap.Entry<>(value, modifier));
         return this;
      }

      public <Value> EnvAttributeMap.Builder set(final EnvAttribute<Value> attribute, final Value value) {
         return this.modify(attribute, AttributeModifier.override(), value);
      }

      public EnvAttributeMap build() {
         return this.entries.isEmpty() ? EnvAttributeMap.EMPTY : new EnvAttributeMap(Map.copyOf(this.entries));
      }
   }

   public record Entry<Value, Argument>(Argument argument, AttributeModifier<Value, Argument> modifier) {
      @SuppressWarnings({"unchecked", "rawtypes"})
      private static <Value> Codec<EnvAttributeMap.Entry<Value, ?>> createCodec(final EnvAttribute<Value> attribute) {
         java.util.function.Function<AttributeModifier<Value, ?>, MapCodec<EnvAttributeMap.Entry<Value, ?>>> full =
            Util.memoize(modifier -> (MapCodec) createFullCodec(attribute, (AttributeModifier) modifier));
         Codec<EnvAttributeMap.Entry<Value, ?>> fullCodec = attribute.type()
            .modifierCodec()
            .dispatch("modifier", EnvAttributeMap.Entry::modifier, full);
         Codec<Either<Value, EnvAttributeMap.Entry<Value, ?>>> either = Codec.either(attribute.valueCodec(), fullCodec);
         return either.xmap(
            e -> e.map(value -> (EnvAttributeMap.Entry<Value, ?>) new EnvAttributeMap.Entry<Value, Value>(value, AttributeModifier.override()), x -> x),
            entry -> entry.modifier() == (Object) AttributeModifier.override()
               ? Either.left((Value) entry.argument())
               : Either.right(entry)
         );
      }

      private static <Value, Argument> MapCodec<EnvAttributeMap.Entry<Value, Argument>> createFullCodec(
         final EnvAttribute<Value> attribute, final AttributeModifier<Value, Argument> modifier
      ) {
         return RecordCodecBuilder.mapCodec(
            i -> i.group(modifier.argumentCodec(attribute).fieldOf("argument").forGetter(EnvAttributeMap.Entry::argument))
               .apply(i, value -> new EnvAttributeMap.Entry<>(value, modifier))
         );
      }

      public Value applyModifier(final Value subject) {
         return this.modifier.apply(subject, this.argument);
      }
   }
}
