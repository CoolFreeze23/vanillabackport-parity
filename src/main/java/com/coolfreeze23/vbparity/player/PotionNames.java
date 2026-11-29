package com.coolfreeze23.vbparity.player;

import com.google.common.collect.MapMaker;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import org.jetbrains.annotations.Nullable;

/**
 * VP-ME07: {@code potion_contents.custom_name} beside 1.21.1's PotionContents record. A decoded instance keeps its name
 * (component values are shared, so stack copies keep it); new instances made by withEffectAdded and the like have none.
 * Two potions that differ only by custom_name still compare equal in 1.21.1 (they can stack), which the current game
 * would not allow.
 */
public final class PotionNames {
    private static final Map<PotionContents, String> NAMES = new MapMaker().weakKeys().makeMap();

    private PotionNames() {
    }

    @Nullable
    public static String name(@Nullable PotionContents contents) {
        return contents == null ? null : NAMES.get(contents);
    }

    @Nullable
    public static String name(ItemStack stack) {
        return name(stack.get(DataComponents.POTION_CONTENTS));
    }

    public static PotionContents named(PotionContents contents, @Nullable String name) {
        if (name != null) {
            PotionContents copy = new PotionContents(contents.potion(), contents.customColor(), contents.customEffects());
            NAMES.put(copy, name);
            return copy;
        }
        return contents;
    }

    public static Codec<PotionContents> withName(Codec<PotionContents> full) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<PotionContents, T>> decode(DynamicOps<T> ops, T input) {
                DataResult<Pair<PotionContents, T>> base = full.decode(ops, input);
                Optional<String> name = ops.get(input, "custom_name").flatMap(ops::getStringValue).result();
                return name.isEmpty() ? base : base.map(p -> Pair.of(named(p.getFirst(), name.get()), p.getSecond()));
            }

            @Override
            public <T> DataResult<T> encode(PotionContents contents, DynamicOps<T> ops, T prefix) {
                DataResult<T> base = full.encode(contents, ops, prefix);
                String name = NAMES.get(contents);
                return name == null ? base : base.flatMap(t -> ops.mergeToMap(t, ops.createString("custom_name"), ops.createString(name)));
            }
        };
    }

    public static StreamCodec<RegistryFriendlyByteBuf, PotionContents> withName(StreamCodec<RegistryFriendlyByteBuf, PotionContents> stream) {
        StreamCodec<io.netty.buffer.ByteBuf, Optional<String>> optionalName = ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8);
        return StreamCodec.of((buf, contents) -> {
            stream.encode(buf, contents);
            optionalName.encode(buf, Optional.ofNullable(NAMES.get(contents)));
        }, buf -> {
            PotionContents contents = stream.decode(buf);
            return named(contents, optionalName.decode(buf).orElse(null));
        });
    }
}
