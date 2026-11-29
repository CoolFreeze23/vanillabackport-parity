package com.coolfreeze23.vbparity.systems.component.consume;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Native 26.2 {@code ConsumeEffect}: dispatched by the {@code minecraft:consume_effect_type} registry. */
public interface ConsumeEffect {
    Codec<ConsumeEffect> CODEC = Codec.lazyInitialized(
        () -> NativeComponents.CONSUME_EFFECT_TYPES.byNameCodec().dispatch(ConsumeEffect::getType, Type::codec));
    StreamCodec<RegistryFriendlyByteBuf, ConsumeEffect> STREAM_CODEC = StreamCodec.recursive(
        self -> ByteBufCodecs.registry(NativeComponents.CONSUME_EFFECT_TYPE_KEY).dispatch(ConsumeEffect::getType, Type::streamCodec));

    Type<? extends ConsumeEffect> getType();

    boolean apply(Level level, ItemStack stack, LivingEntity user);

    record Type<T extends ConsumeEffect>(MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {
        public static final Type<ApplyStatusEffectsConsumeEffect> APPLY_EFFECTS =
            new Type<>(ApplyStatusEffectsConsumeEffect.CODEC, ApplyStatusEffectsConsumeEffect.STREAM_CODEC);
        public static final Type<RemoveStatusEffectsConsumeEffect> REMOVE_EFFECTS =
            new Type<>(RemoveStatusEffectsConsumeEffect.CODEC, RemoveStatusEffectsConsumeEffect.STREAM_CODEC);
        public static final Type<ClearAllStatusEffectsConsumeEffect> CLEAR_ALL_EFFECTS =
            new Type<>(ClearAllStatusEffectsConsumeEffect.CODEC, ClearAllStatusEffectsConsumeEffect.STREAM_CODEC);
        public static final Type<TeleportRandomlyConsumeEffect> TELEPORT_RANDOMLY =
            new Type<>(TeleportRandomlyConsumeEffect.CODEC, TeleportRandomlyConsumeEffect.STREAM_CODEC);
        public static final Type<PlaySoundConsumeEffect> PLAY_SOUND =
            new Type<>(PlaySoundConsumeEffect.CODEC, PlaySoundConsumeEffect.STREAM_CODEC);
    }
}
