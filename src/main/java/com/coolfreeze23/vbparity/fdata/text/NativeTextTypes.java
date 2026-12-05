package com.coolfreeze23.vbparity.fdata.text;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.contents.BlockDataSource;
import net.minecraft.network.chat.contents.DataSource;
import net.minecraft.network.chat.contents.EntityDataSource;
import net.minecraft.network.chat.contents.NbtContents;
import net.minecraft.network.chat.contents.SelectorContents;
import net.minecraft.util.StringRepresentable;

/**
 * The text component content types the add-on reads in place of (or next to) the 1.21.1 ones:
 * <ul>
 * <li>FIN-SERVER-13 {@code nbt}: the native codec with {@code plain} (and {@code interpret} + {@code plain} rejected);</li>
 * <li>FIN-SERVER-15 {@code selector} and {@code nbt}: an invalid selector, NBT path, block position or entity selector
 * is a decode error (switch {@code native_text_component_validation});</li>
 * <li>FIN-SERVER-14 {@code object}.</li>
 * </ul>
 */
public final class NativeTextTypes {
    private NativeTextTypes() {
    }

    private static boolean validate() {
        return ParityConfig.on(ParityConfig.NATIVE_TEXT_COMPONENT_VALIDATION);
    }

    private static DataResult<DataSource> validSource(DataSource source) {
        if (!validate()) {
            return DataResult.success(source);
        }
        if (source instanceof BlockDataSource block && block.compiledPos() == null) {
            return DataResult.error(() -> "Invalid coordinates: " + block.posPattern());
        }
        if (source instanceof EntityDataSource entity && entity.compiledSelector() == null) {
            return DataResult.error(() -> "Invalid selector: " + entity.selectorPattern());
        }
        return DataResult.success(source);
    }

    private static final MapCodec<NativeNbtContents> NBT_CODEC = RecordCodecBuilder.<NativeNbtContents>mapCodec(i -> i.group(
        Codec.STRING.fieldOf("nbt").forGetter(NbtContents::getNbtPath),
        Codec.BOOL.lenientOptionalFieldOf("interpret", false).forGetter(NbtContents::isInterpreting),
        Codec.BOOL.lenientOptionalFieldOf("plain", false).forGetter(NativeNbtContents::isPlain),
        Codec.lazyInitialized(() -> ComponentSerialization.CODEC).lenientOptionalFieldOf("separator").forGetter(NbtContents::getSeparator),
        DataSource.CODEC.forGetter(NbtContents::getDataSource)
    ).apply(i, NativeNbtContents::new)).validate(c -> {
        if (c.isInterpreting() && c.isPlain()) {
            return DataResult.error(() -> "'interpret' and 'plain' flags can't be both on");
        }
        if (validate() && NativeNbtContents.compile(c.getNbtPath()) == null) {
            return DataResult.error(() -> "Invalid NBT path: " + c.getNbtPath());
        }
        return validSource(c.getDataSource()).map(s -> c);
    });

    /** Decodes with the native codec; writes {@code plain} only when it is set (a 1.21.1 reader ignores it). */
    private static final MapCodec<NbtContents> NBT_MAP_CODEC = new MapCodec<>() {
        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return NBT_CODEC.keys(ops);
        }

        @Override
        public <T> DataResult<NbtContents> decode(DynamicOps<T> ops, MapLike<T> input) {
            return NBT_CODEC.decode(ops, input).map(c -> (NbtContents) c);
        }

        @Override
        public <T> RecordBuilder<T> encode(NbtContents input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            if (input instanceof NativeNbtContents n) {
                RecordBuilder<T> out = NbtContents.CODEC.encode(input, ops, prefix);
                return n.isPlain() ? out.add("plain", ops.createBoolean(true)) : out;
            }
            return NbtContents.CODEC.encode(input, ops, prefix);
        }
    };

    /** The native {@code nbt} type; {@link NativeNbtContents#type()} returns it so saving keeps {@code plain}. */
    public static final ComponentContents.Type<NbtContents> NBT = new ComponentContents.Type<>(NBT_MAP_CODEC, "nbt");

    private static final MapCodec<SelectorContents> SELECTOR_CODEC = SelectorContents.CODEC.validate(c -> !validate() || c.getSelector() != null
        ? DataResult.success(c) : DataResult.error(() -> "Invalid selector: " + c.getPattern()));

    public static final ComponentContents.Type<SelectorContents> SELECTOR = new ComponentContents.Type<>(SELECTOR_CODEC, "selector");

    /**
     * The content types of ComponentSerialization.createCodec with the native nbt and selector readers and the object
     * type added. Only types with these exact 1.21.1 instances are swapped; anything a mod added stays.
     */
    public static StringRepresentable[] withNativeTypes(StringRepresentable[] types) {
        List<StringRepresentable> out = new ArrayList<>(types.length + 1);
        boolean hasObject = false;
        for (StringRepresentable type : types) {
            if (type == NbtContents.TYPE) {
                out.add(NBT);
            } else if (type == SelectorContents.TYPE) {
                out.add(SELECTOR);
            } else {
                out.add(type);
            }
            hasObject |= "object".equals(type.getSerializedName());
        }
        if (!hasObject) {
            out.add(ObjectTextContents.TYPE);
        }
        return out.toArray(java.util.Arrays.copyOf(types, 0));
    }
}
