package com.coolfreeze23.vbparity.ldata.slots;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.SlotRange;
import net.minecraft.world.inventory.SlotRanges;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.ContainerComponentManipulator;
import net.minecraft.world.level.storage.loot.ContainerComponentManipulators;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * DATA-L01: port of the native slot-source system ({@code net.minecraft.world.item.slot}: {@code SlotSources} and its
 * six types {@code group}, {@code filtered}, {@code limit_slots}, {@code slot_range}, {@code contents}, {@code empty}), read
 * by the {@code minecraft:slots} loot entry ({@link SlotLoot}). Types are looked up by id here instead of a built-in
 * registry (1.21.1 has none); {@link #register} adds more. An entity's slots are its 1.21.1 {@code getSlot} slots and a
 * block entity's those of its {@code Container} (native {@code SlotProvider}); slot names are native's.
 */
public final class SlotSources {
    private static final Map<ResourceLocation, MapCodec<? extends SlotSource>> TYPES = new LinkedHashMap<>();
    private static final Codec<MapCodec<? extends SlotSource>> TYPE_CODEC =
        ResourceLocation.CODEC.<MapCodec<? extends SlotSource>>comapFlatMap(SlotSources::typeOf, SlotSources::idOf);
    public static final Codec<SlotSource> TYPED_CODEC = TYPE_CODEC.<SlotSource>dispatch(SlotSource::codec, SlotSources::identity);
    public static final Codec<SlotSource> CODEC = Codec.lazyInitialized(() -> Codec.withAlternative(TYPED_CODEC, Group.INLINE_CODEC));

    static {
        register("group", Group.MAP_CODEC);
        register("filtered", Filtered.MAP_CODEC);
        register("limit_slots", Limit.MAP_CODEC);
        register("slot_range", Range.MAP_CODEC);
        register("contents", Contents.MAP_CODEC);
        register("empty", Empty.MAP_CODEC);
    }

    private SlotSources() {
    }

    public static synchronized void register(String path, MapCodec<? extends SlotSource> codec) {
        TYPES.put(ResourceLocation.withDefaultNamespace(path), codec);
    }

    private static DataResult<MapCodec<? extends SlotSource>> typeOf(ResourceLocation id) {
        MapCodec<? extends SlotSource> codec = TYPES.get(id);
        if (codec == null) {
            return DataResult.error(() -> "Unknown slot source type: " + id);
        }
        return DataResult.success(codec);
    }

    private static MapCodec<? extends SlotSource> identity(MapCodec<? extends SlotSource> codec) {
        return codec;
    }

    private static ResourceLocation idOf(MapCodec<? extends SlotSource> codec) {
        for (Map.Entry<ResourceLocation, MapCodec<? extends SlotSource>> e : TYPES.entrySet()) {
            if (e.getValue() == codec) {
                return e.getKey();
            }
        }
        throw new IllegalStateException("Unregistered slot source type " + codec);
    }

    /** Native {@code SlotSources.group}. */
    static Function<LootContext, SlotCollection> group(Collection<? extends SlotSource> list) {
        List<SlotSource> terms = List.copyOf(list);
        return switch (terms.size()) {
            case 0 -> context -> SlotCollection.EMPTY;
            case 1 -> terms.get(0)::provide;
            case 2 -> {
                SlotSource first = terms.get(0);
                SlotSource second = terms.get(1);
                yield context -> SlotCollection.concat(first.provide(context), second.provide(context));
            }
            default -> context -> {
                List<SlotCollection> collections = new ArrayList<>();
                for (SlotSource term : terms) {
                    collections.add(term.provide(context));
                }
                return SlotCollection.concat(collections);
            };
        };
    }

    // ------------------------------------------------------------------ types

    /** Native {@code GroupSlotSource} (also the inline list form). */
    public static final class Group implements SlotSource {
        public static final MapCodec<Group> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SlotSources.CODEC.listOf().fieldOf("terms").forGetter(t -> t.terms)).apply(i, Group::new));
        public static final Codec<Group> INLINE_CODEC = SlotSources.CODEC.listOf().xmap(Group::new, t -> t.terms);
        private final List<SlotSource> terms;
        private final Function<LootContext, SlotCollection> provider;

        Group(List<SlotSource> terms) {
            this.terms = terms;
            this.provider = group(terms);
        }

        @Override
        public MapCodec<Group> codec() {
            return MAP_CODEC;
        }

        @Override
        public SlotCollection provide(LootContext context) {
            return this.provider.apply(context);
        }

        @Override
        public void validate(ValidationContext context) {
            SlotSource.super.validate(context);
            for (int i = 0; i < this.terms.size(); i++) {
                this.terms.get(i).validate(context.forChild("terms[" + i + "]"));
            }
        }
    }

    /** Native {@code TransformedSlotSource} subclasses share the {@code slot_source} field. */
    public abstract static class Transformed implements SlotSource {
        protected final SlotSource slotSource;

        protected Transformed(SlotSource slotSource) {
            this.slotSource = slotSource;
        }

        protected abstract SlotCollection transform(SlotCollection slots);

        @Override
        public final SlotCollection provide(LootContext context) {
            return this.transform(this.slotSource.provide(context));
        }

        @Override
        public void validate(ValidationContext context) {
            SlotSource.super.validate(context);
            this.slotSource.validate(context.forChild("slot_source"));
        }
    }

    /** Native {@code FilteredSlotSource}. */
    public static final class Filtered extends Transformed {
        public static final MapCodec<Filtered> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SlotSources.CODEC.fieldOf("slot_source").forGetter(t -> t.slotSource),
                ItemPredicate.CODEC.fieldOf("item_filter").forGetter(t -> t.filter))
            .apply(i, Filtered::new));
        private final ItemPredicate filter;

        Filtered(SlotSource slotSource, ItemPredicate filter) {
            super(slotSource);
            this.filter = filter;
        }

        @Override
        public MapCodec<Filtered> codec() {
            return MAP_CODEC;
        }

        @Override
        protected SlotCollection transform(SlotCollection slots) {
            return slots.filter(this.filter);
        }
    }

    /** Native {@code LimitSlotSource}. */
    public static final class Limit extends Transformed {
        public static final MapCodec<Limit> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SlotSources.CODEC.fieldOf("slot_source").forGetter(t -> t.slotSource),
                ExtraCodecs.POSITIVE_INT.fieldOf("limit").forGetter(t -> t.limit))
            .apply(i, Limit::new));
        private final int limit;

        Limit(SlotSource slotSource, int limit) {
            super(slotSource);
            this.limit = limit;
        }

        @Override
        public MapCodec<Limit> codec() {
            return MAP_CODEC;
        }

        @Override
        protected SlotCollection transform(SlotCollection slots) {
            return slots.limit(this.limit);
        }
    }

    /** Native {@code ContentsSlotSource}: the items inside a container component (container, bundle, charged projectiles). */
    public static final class Contents extends Transformed {
        public static final MapCodec<Contents> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SlotSources.CODEC.fieldOf("slot_source").forGetter(t -> t.slotSource),
                ContainerComponentManipulators.CODEC.fieldOf("component").forGetter(t -> t.component))
            .apply(i, Contents::new));
        private final ContainerComponentManipulator<?> component;

        Contents(SlotSource slotSource, ContainerComponentManipulator<?> component) {
            super(slotSource);
            this.component = component;
        }

        @Override
        public MapCodec<Contents> codec() {
            return MAP_CODEC;
        }

        @Override
        protected SlotCollection transform(SlotCollection slots) {
            return slots.flatMap(stack -> contents(this.component, stack));
        }

        /** Native {@code ContainerComponentManipulator.getSlots}. */
        private static <T> SlotCollection contents(ContainerComponentManipulator<T> manipulator, ItemStack stack) {
            return () -> {
                T contents = stack.get(manipulator.type());
                return contents != null ? manipulator.getContents(contents).filter(s -> !s.isEmpty()) : java.util.stream.Stream.empty();
            };
        }
    }

    /** Native {@code EmptySlotSource}. */
    public static final class Empty implements SlotSource {
        public static final Empty INSTANCE = new Empty();
        public static final MapCodec<Empty> MAP_CODEC = MapCodec.unit(INSTANCE);

        @Override
        public MapCodec<Empty> codec() {
            return MAP_CODEC;
        }

        @Override
        public SlotCollection provide(LootContext context) {
            return SlotCollection.EMPTY;
        }
    }

    /** Native {@code RangeSlotSource}: named slots of an entity or block entity of the context. */
    public static final class Range implements SlotSource {
        /** Native {@code LootContextArg.ENTITY_OR_BLOCK}: entity targets and {@code block_entity}. */
        private static final Map<String, LootContextParam<?>> SOURCES = new LinkedHashMap<>();
        private static final Codec<LootContextParam<?>> SOURCE_CODEC;

        static {
            SOURCES.put("this", LootContextParams.THIS_ENTITY);
            SOURCES.put("attacker", LootContextParams.ATTACKING_ENTITY);
            SOURCES.put("direct_attacker", LootContextParams.DIRECT_ATTACKING_ENTITY);
            SOURCES.put("attacking_player", LootContextParams.LAST_DAMAGE_PLAYER);
            SOURCES.put("target_entity", NativeLootFields.TARGET_ENTITY);
            SOURCES.put("interacting_entity", NativeLootFields.INTERACTING_ENTITY);
            SOURCES.put("block_entity", LootContextParams.BLOCK_ENTITY);
            SOURCE_CODEC = Codec.STRING.comapFlatMap(name -> {
                LootContextParam<?> param = SOURCES.get(name);
                return param != null ? DataResult.success(param) : DataResult.error(() -> "Invalid source " + name);
            }, param -> {
                for (Map.Entry<String, LootContextParam<?>> e : SOURCES.entrySet()) {
                    if (e.getValue() == param) {
                        return e.getKey();
                    }
                }
                throw new IllegalStateException("Unknown source " + param);
            });
        }

        public static final MapCodec<Range> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SOURCE_CODEC.fieldOf("source").forGetter(t -> t.source),
                NativeSlotRanges.CODEC.fieldOf("slots").forGetter(t -> t.slotRange))
            .apply(i, Range::new));
        private final LootContextParam<?> source;
        private final SlotRange slotRange;

        Range(LootContextParam<?> source, SlotRange slotRange) {
            this.source = source;
            this.slotRange = slotRange;
        }

        @Override
        public MapCodec<Range> codec() {
            return MAP_CODEC;
        }

        @Override
        public Set<LootContextParam<?>> getReferencedContextParams() {
            return Set.of(this.source);
        }

        @Override
        public SlotCollection provide(LootContext context) {
            Object holder = context.getParamOrNull(this.source);
            if (holder == null) {
                return SlotCollection.EMPTY;
            }
            List<SlotAccess> slots = new ArrayList<>();
            IntList ids = this.slotRange.slots();
            for (int i = 0; i < ids.size(); i++) {
                SlotAccess access = slot(holder, ids.getInt(i));
                if (access != null) {
                    slots.add(access);
                }
            }
            return SlotCollection.of(slots);
        }

        /** Native {@code SlotProvider.getSlot}: null for a slot the holder does not have. */
        @org.jetbrains.annotations.Nullable
        private static SlotAccess slot(Object holder, int id) {
            if (holder instanceof Entity entity) {
                SlotAccess access = entity.getSlot(id);
                return access == SlotAccess.NULL ? null : access;
            }
            if (holder instanceof Container container) {
                return id >= 0 && id < container.getContainerSize() ? SlotAccess.forContainer(container, id) : null;
            }
            return null;
        }
    }

    /**
     * Native {@code SlotRanges} names. Same ids as 1.21.1's; native renamed {@code villager.*} to {@code mob.inventory.*}
     * and {@code horse.saddle} to {@code saddle} (read here from the 1.21.1 horse saddle slot, 400).
     */
    public static final class NativeSlotRanges {
        private static final Map<String, SlotRange> BY_NAME = new LinkedHashMap<>();
        public static final Codec<SlotRange> CODEC;

        static {
            SlotRanges.allNames().forEach(name -> {
                SlotRange range = Objects.requireNonNull(SlotRanges.nameToIds(name));
                if (name.startsWith("villager.")) {
                    String nativeName = "mob.inventory." + name.substring("villager.".length());
                    BY_NAME.put(nativeName, SlotRange.of(nativeName, range.slots()));
                } else if (name.equals("horse.saddle")) {
                    BY_NAME.put("saddle", SlotRange.of("saddle", range.slots()));
                } else {
                    BY_NAME.put(name, range);
                }
            });
            CODEC = Codec.STRING.comapFlatMap(name -> {
                SlotRange range = BY_NAME.get(name);
                return range != null ? DataResult.success(range) : DataResult.error(() -> "Unknown slot range: " + name);
            }, SlotRange::getSerializedName);
        }

        private NativeSlotRanges() {
        }

        public static IntList ids(String name) {
            SlotRange range = BY_NAME.get(name);
            return range == null ? new IntArrayList() : range.slots();
        }
    }
}
