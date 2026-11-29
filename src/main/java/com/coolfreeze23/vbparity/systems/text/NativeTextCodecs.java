package com.coolfreeze23.vbparity.systems.text;

import com.google.common.base.Suppliers;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.net.URISyntaxException;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-28. The current game's text codecs where 1.21.1 reads something else:
 * <ul>
 * <li>style keys {@code click_event} (per-action fields), {@code hover_event} (inline fields) and {@code shadow_color};
 * when a style has both the 1.21.1 and the current game's key, the current game's wins;</li>
 * <li>text stored as an NBT/JSON component where 1.21.1 stores a JSON string (item names and lore, book pages, sign
 * lines, map banners, and the custom names of entities and block entities).</li>
 * </ul>
 * Writing keeps the 1.21.1 shape, so saves stay readable without this mod, except for what only the current game has
 * (the shadow colour, show_dialog and custom clicks), which is written with the current game's keys.
 */
public final class NativeTextCodecs {
    private NativeTextCodecs() {
    }

    /** Native {@code ExtraCodecs.NBT}: any value, kept as NBT. */
    public static final Codec<Tag> NBT = Codec.PASSTHROUGH.xmap(d -> d.convert(NbtOps.INSTANCE).getValue(), t -> new Dynamic<>(NbtOps.INSTANCE, t));

    private static final Codec<String> CHAT_STRING = Codec.STRING.validate(string -> {
        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            if (!StringUtil.isAllowedChatCharacter(c)) {
                return DataResult.error(() -> "Disallowed chat character: '" + c + "'");
            }
        }
        return DataResult.success(string);
    });

    private static final Codec<String> UNTRUSTED_URI = Codec.STRING.comapFlatMap(string -> {
        try {
            return DataResult.success(Util.parseAndValidateUntrustedUri(string).toString());
        } catch (URISyntaxException e) {
            return DataResult.error(e::getMessage);
        }
    }, s -> s);

    // ---- click_event ----

    private static MapCodec<ClickEvent> valueEvent(ClickEvent.Action action, String field, Codec<String> codec) {
        return codec.fieldOf(field).xmap(v -> new ClickEvent(action, v), ClickEvent::getValue);
    }

    private static final MapCodec<ClickEvent> RUN_COMMAND = CHAT_STRING.fieldOf("command").xmap(
        // 1.21.1 clients only run commands that start with "/"; the current game adds it when missing.
        command -> new ClickEvent(ClickEvent.Action.RUN_COMMAND, command.startsWith("/") ? command : "/" + command), ClickEvent::getValue);
    private static final MapCodec<ClickEvent> CHANGE_PAGE = ExtraCodecs.POSITIVE_INT.fieldOf("page").xmap(
        page -> new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(page)), event -> Integer.parseInt(event.getValue()));
    private static final MapCodec<ClickEvent> SHOW_DIALOG = NBT.fieldOf("dialog").flatXmap(
        dialog -> NativeClickHooks.validateDialog(dialog).map(NativeClickEvent::showDialog),
        (ClickEvent event) -> event instanceof NativeClickEvent n && n.kind() == NativeClickEvent.Kind.SHOW_DIALOG ? DataResult.<Tag>success(n.dialog())
            : DataResult.<Tag>error(() -> "Not a dialog click: " + event));
    private static final MapCodec<NativeClickEvent> CUSTOM_FIELDS = RecordCodecBuilder.mapCodec(i -> i.group(
        ResourceLocation.CODEC.fieldOf("id").forGetter(NativeClickEvent::id),
        NBT.optionalFieldOf("payload").forGetter(NativeClickEvent::payload)
    ).apply(i, NativeClickEvent::custom));
    private static final MapCodec<ClickEvent> CUSTOM = CUSTOM_FIELDS.flatXmap((NativeClickEvent event) -> DataResult.<ClickEvent>success(event),
        (ClickEvent event) -> event instanceof NativeClickEvent n && n.kind() == NativeClickEvent.Kind.CUSTOM ? DataResult.<NativeClickEvent>success(n)
            : DataResult.<NativeClickEvent>error(() -> "Not a custom click: " + event));

    private static String clickActionName(ClickEvent event) {
        return event instanceof NativeClickEvent n ? n.kind().id : event.getAction().getSerializedName();
    }

    private static DataResult<MapCodec<? extends ClickEvent>> clickCodec(String action) {
        return switch (action) {
            case "open_url" -> DataResult.success(valueEvent(ClickEvent.Action.OPEN_URL, "url", UNTRUSTED_URI));
            case "run_command" -> DataResult.success(RUN_COMMAND);
            case "suggest_command" -> DataResult.success(valueEvent(ClickEvent.Action.SUGGEST_COMMAND, "command", CHAT_STRING));
            case "show_dialog" -> DataResult.success(SHOW_DIALOG);
            case "change_page" -> DataResult.success(CHANGE_PAGE);
            case "copy_to_clipboard" -> DataResult.success(valueEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, "value", Codec.STRING));
            case "custom" -> DataResult.success(CUSTOM);
            // open_file exists natively but is not allowed from server data.
            case "open_file" -> DataResult.error(() -> "Click event type not allowed: open_file");
            default -> DataResult.error(() -> "Unknown element name:" + action);
        };
    }

    /** Native {@code ClickEvent.CODEC} ({@code action} plus that action's fields), producing 1.21.1 click events. */
    public static final Codec<ClickEvent> CLICK_EVENT = Codec.STRING.partialDispatch("action",
        (ClickEvent event) -> DataResult.success(clickActionName(event)), NativeTextCodecs::clickCodec);

    // ---- hover_event ----

    private static final Supplier<MapCodec<HoverEvent>> SHOW_TEXT = Suppliers.memoize(() -> ComponentSerialization.CODEC.fieldOf("value")
        .xmap(text -> new HoverEvent(HoverEvent.Action.SHOW_TEXT, text), e -> e.getValue(HoverEvent.Action.SHOW_TEXT)));
    private static final Supplier<MapCodec<HoverEvent>> SHOW_ITEM = Suppliers.memoize(() -> RecordCodecBuilder.<ItemStack>mapCodec(i -> i.group(
        ItemStack.ITEM_NON_AIR_CODEC.fieldOf("id").forGetter(ItemStack::getItemHolder),
        ExtraCodecs.intRange(1, 99).optionalFieldOf("count", 1).forGetter(ItemStack::getCount),
        DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(ItemStack::getComponentsPatch)
    ).apply(i, ItemStack::new)).xmap(stack -> new HoverEvent(HoverEvent.Action.SHOW_ITEM, new HoverEvent.ItemStackInfo(stack)),
        e -> e.getValue(HoverEvent.Action.SHOW_ITEM).getItemStack()));
    private static final Supplier<MapCodec<HoverEvent>> SHOW_ENTITY = Suppliers.memoize(() -> RecordCodecBuilder.<HoverEvent.EntityTooltipInfo>mapCodec(
        i -> i.group(
            BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("id").forGetter(info -> info.type),
            UUIDUtil.LENIENT_CODEC.fieldOf("uuid").forGetter(info -> info.id),
            ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(info -> info.name)
        ).apply(i, HoverEvent.EntityTooltipInfo::new)
    ).xmap(info -> new HoverEvent(HoverEvent.Action.SHOW_ENTITY, info), e -> e.getValue(HoverEvent.Action.SHOW_ENTITY)));

    private static DataResult<MapCodec<? extends HoverEvent>> hoverCodec(String action) {
        return switch (action) {
            case "show_text" -> DataResult.success(SHOW_TEXT.get());
            case "show_item" -> DataResult.success(SHOW_ITEM.get());
            case "show_entity" -> DataResult.success(SHOW_ENTITY.get());
            default -> DataResult.error(() -> "Unknown element name:" + action);
        };
    }

    /** Native {@code HoverEvent.CODEC} ({@code action} plus inline fields), producing 1.21.1 hover events. */
    public static final Codec<HoverEvent> HOVER_EVENT = Codec.STRING.partialDispatch("action",
        (HoverEvent event) -> DataResult.success(event.getAction().getSerializedName()), NativeTextCodecs::hoverCodec);

    // ---- Style ----

    /** Wraps the 1.21.1 style map codec with the current game's keys. */
    public static MapCodec<Style> nativeStyle(MapCodec<Style> base) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.concat(base.keys(ops), Stream.of("click_event", "hover_event", "shadow_color").map(ops::createString));
            }

            @Override
            public <T> DataResult<Style> decode(DynamicOps<T> ops, MapLike<T> input) {
                DataResult<Style> result = base.decode(ops, input);
                if (!TextSwitches.text()) {
                    return result;
                }
                T click = input.get("click_event");
                T hover = input.get("hover_event");
                T shadow = input.get("shadow_color");
                if (click == null && hover == null && shadow == null) {
                    return result;
                }
                return result.flatMap(style -> {
                    Style out = style;
                    if (click != null) {
                        DataResult<ClickEvent> event = CLICK_EVENT.parse(ops, click);
                        if (event.error().isPresent()) {
                            return DataResult.<Style>error(() -> "click_event: " + event.error().get().message());
                        }
                        out = out.withClickEvent(event.getOrThrow());
                    }
                    if (hover != null) {
                        DataResult<HoverEvent> event = HOVER_EVENT.parse(ops, hover);
                        if (event.error().isPresent()) {
                            return DataResult.<Style>error(() -> "hover_event: " + event.error().get().message());
                        }
                        out = out.withHoverEvent(event.getOrThrow());
                    }
                    if (shadow != null) {
                        DataResult<Integer> argb = ExtraCodecs.ARGB_COLOR_CODEC.parse(ops, shadow);
                        if (argb.error().isPresent()) {
                            return DataResult.<Style>error(() -> "shadow_color: " + argb.error().get().message());
                        }
                        out = NativeShadow.withShadow(out, argb.getOrThrow());
                    }
                    return DataResult.<Style>success(out);
                });
            }

            @Override
            public <T> RecordBuilder<T> encode(Style style, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                ClickEvent click = style.getClickEvent();
                Style plain = click instanceof NativeClickEvent ? style.withClickEvent(null) : style;
                RecordBuilder<T> builder = base.encode(plain, ops, prefix);
                Integer shadow = NativeShadow.get(style);
                if (shadow != null) {
                    builder.add("shadow_color", ops.createInt(shadow));
                }
                if (click instanceof NativeClickEvent) {
                    builder.add("click_event", CLICK_EVENT.encodeStart(ops, click));
                }
                return builder;
            }

            @Override
            public String toString() {
                return "NativeStyle[" + base + "]";
            }
        };
    }

    // ---- flat (JSON string) component codecs ----

    /**
     * 1.21.1's {@code ComponentSerialization.flatCodec}: a JSON string. The current game stores these as components, so
     * a non-string value is read with the component codec, and a string that is not a JSON component is literal text
     * (as the current game reads every string). Strings that are JSON components keep their 1.21.1 meaning, so 1.21.1
     * saves keep their names. Writing stays a JSON string.
     */
    public static Codec<Component> nativeFlat(Codec<Component> base, int maxSize) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<Component, T>> decode(DynamicOps<T> ops, T input) {
                if (!TextSwitches.text()) {
                    return base.decode(ops, input);
                }
                Optional<String> string = ops.getStringValue(input).result();
                if (string.isEmpty()) {
                    return ComponentSerialization.CODEC.decode(ops, input);
                }
                DataResult<Pair<Component, T>> json = base.decode(ops, input);
                if (json.result().isPresent() || string.get().length() > maxSize) {
                    return json;
                }
                return DataResult.success(Pair.<Component, T>of(Component.literal(string.get()), ops.empty()));
            }

            @Override
            public <T> DataResult<T> encode(Component input, DynamicOps<T> ops, T prefix) {
                return base.encode(input, ops, prefix);
            }

            @Override
            public String toString() {
                return "NativeFlat[" + base + "]";
            }
        };
    }

    /**
     * Entities and block entities read their names (and text displays their text) as a JSON string. A component in NBT
     * form, as the current game writes it, is turned into that JSON string first; a string that is not JSON becomes
     * literal text. Returns the tag itself when nothing changes, else a changed copy.
     */
    public static CompoundTag normalizeTextKeys(CompoundTag tag, @Nullable HolderLookup.Provider registries, String... keys) {
        if (!TextSwitches.text() || registries == null) {
            return tag;
        }
        CompoundTag out = tag;
        for (String key : keys) {
            Tag value = tag.get(key);
            if (value == null) {
                continue;
            }
            Component component = null;
            if (value.getId() == Tag.TAG_STRING) {
                String s = value.getAsString();
                if (s.isEmpty() || isJsonComponent(s, registries)) {
                    continue;
                }
                component = Component.literal(s);
            } else {
                component = ComponentSerialization.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), value).result().orElse(null);
                if (component == null) {
                    continue;
                }
            }
            if (out == tag) {
                out = tag.copy();
            }
            out.putString(key, Component.Serializer.toJson(component, registries));
        }
        return out;
    }

    private static boolean isJsonComponent(String s, HolderLookup.Provider registries) {
        try {
            return Component.Serializer.fromJson(s, registries) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
