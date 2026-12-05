package com.coolfreeze23.vbparity.fformats.format;

import com.coolfreeze23.vbparity.copper.CopperShelf;
import com.google.common.collect.HashMultiset;
import com.google.common.collect.Multiset;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.Level;

/** Port of the current game's SelectItemModelProperties (the "property" and "cases" of a minecraft:select item model). */
public final class Selects {
    public interface SelectProperty<T> {
        @Nullable
        T get(Ctx ctx);

        Type<? extends SelectProperty<T>, T> type();
    }

    /** One {@code when} list and its model. */
    public record SwitchCase<T>(List<T> values, ModelNode model) {
        static <T> Codec<SwitchCase<T>> codec(Codec<T> valueCodec) {
            return RecordCodecBuilder.create(i -> i.group(
                FfCodecs.nonEmptyList(FfCodecs.compactList(valueCodec)).fieldOf("when").forGetter(SwitchCase::values),
                ModelNode.CODEC.fieldOf("model").forGetter(SwitchCase::model)).apply(i, SwitchCase::new));
        }
    }

    /** The property and its cases (native SelectItemModel.UnbakedSwitch). */
    public record Switch<P extends SelectProperty<T>, T>(P property, List<SwitchCase<T>> cases) {
        public static final MapCodec<Switch<?, ?>> MAP_CODEC = Selects.IDS.codec().dispatchMap("property",
            s -> s.property().type(), Type::switchCodec);
    }

    public record Type<P extends SelectProperty<T>, T>(MapCodec<Switch<P, T>> switchCodec) {
        static <P extends SelectProperty<T>, T> Type<P, T> create(MapCodec<P> propertyCodec, Codec<T> valueCodec) {
            MapCodec<Switch<P, T>> codec = RecordCodecBuilder.mapCodec(i -> i.group(
                propertyCodec.forGetter(Switch::property),
                casesField(valueCodec).forGetter(Switch::cases)).apply(i, Switch::new));
            return new Type<>(codec);
        }

        static <T> MapCodec<List<SwitchCase<T>>> casesField(Codec<T> valueCodec) {
            return SwitchCase.codec(valueCodec).listOf().validate(Type::validateCases).fieldOf("cases");
        }

        private static <T> DataResult<List<SwitchCase<T>>> validateCases(List<SwitchCase<T>> cases) {
            if (cases.isEmpty()) {
                return DataResult.error(() -> "Empty case list");
            }
            Multiset<T> counts = HashMultiset.create();
            for (SwitchCase<T> c : cases) {
                counts.addAll(c.values());
            }
            return counts.size() != counts.entrySet().size()
                ? DataResult.error(() -> "Duplicate case conditions: " + counts.entrySet().stream().filter(e -> e.getCount() > 1)
                    .map(e -> String.valueOf(e.getElement())).collect(Collectors.joining(", ")))
                : DataResult.success(cases);
        }
    }

    static final FfCodecs.IdMapper<Type<?, ?>> IDS = new FfCodecs.IdMapper<>();

    private Selects() {
    }

    public record CustomModelDataString(int index) implements SelectProperty<String> {
        static final Type<CustomModelDataString, String> TYPE = Type.create(RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("index", 0).forGetter(CustomModelDataString::index)).apply(i, CustomModelDataString::new)), Codec.STRING);

        @Override
        public String get(Ctx ctx) {
            return ModelData.string(ctx.stack, this.index);
        }

        @Override
        public Type<CustomModelDataString, String> type() {
            return TYPE;
        }
    }

    public record MainHand() implements SelectProperty<HumanoidArm> {
        static final Type<MainHand, HumanoidArm> TYPE = Type.create(MapCodec.unit(new MainHand()), HumanoidArm.CODEC);

        @Override
        public HumanoidArm get(Ctx ctx) {
            return ctx.living == null ? null : ctx.living.getMainArm();
        }

        @Override
        public Type<MainHand, HumanoidArm> type() {
            return TYPE;
        }
    }

    /** Native CrossbowItem.ChargeType. */
    public enum ChargeType implements StringRepresentable {
        NONE("none"),
        ARROW("arrow"),
        ROCKET("rocket");

        public static final Codec<ChargeType> CODEC = StringRepresentable.fromEnum(ChargeType::values);
        private final String name;

        ChargeType(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public record Charge() implements SelectProperty<ChargeType> {
        static final Type<Charge, ChargeType> TYPE = Type.create(MapCodec.unit(new Charge()), ChargeType.CODEC);

        @Override
        public ChargeType get(Ctx ctx) {
            ChargedProjectiles projectiles = ctx.stack.get(DataComponents.CHARGED_PROJECTILES);
            if (projectiles == null || projectiles.isEmpty()) {
                return ChargeType.NONE;
            }
            return projectiles.contains(Items.FIREWORK_ROCKET) ? ChargeType.ROCKET : ChargeType.ARROW;
        }

        @Override
        public Type<Charge, ChargeType> type() {
            return TYPE;
        }
    }

    public record TrimMaterialProperty() implements SelectProperty<ResourceKey<TrimMaterial>> {
        static final Type<TrimMaterialProperty, ResourceKey<TrimMaterial>> TYPE = Type.create(MapCodec.unit(new TrimMaterialProperty()),
            ResourceKey.codec(Registries.TRIM_MATERIAL));

        @Override
        public ResourceKey<TrimMaterial> get(Ctx ctx) {
            ArmorTrim trim = ctx.stack.get(DataComponents.TRIM);
            return trim == null ? null : trim.material().unwrapKey().orElse(null);
        }

        @Override
        public Type<TrimMaterialProperty, ResourceKey<TrimMaterial>> type() {
            return TYPE;
        }
    }

    public record ItemBlockState(String property) implements SelectProperty<String> {
        static final Type<ItemBlockState, String> TYPE = Type.create(RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("block_state_property").forGetter(ItemBlockState::property)).apply(i, ItemBlockState::new)), Codec.STRING);

        @Override
        public String get(Ctx ctx) {
            BlockItemStateProperties props = ctx.stack.get(DataComponents.BLOCK_STATE);
            return props == null ? null : props.properties().get(this.property);
        }

        @Override
        public Type<ItemBlockState, String> type() {
            return TYPE;
        }
    }

    /** Native ItemDisplayContext codec: the 1.21.1 names, plus on_shelf (this add-on's copper shelf context). */
    static final Codec<ItemDisplayContext> DISPLAY_CONTEXT = Codec.STRING.comapFlatMap(name -> {
        if (name.equals("on_shelf")) {
            return DataResult.success(CopperShelf.onShelf());
        }
        for (ItemDisplayContext c : ItemDisplayContext.values()) {
            if (c.getSerializedName().equals(name)) {
                return DataResult.success(c);
            }
        }
        return DataResult.error(() -> "Unknown display context: " + name);
    }, c -> c == CopperShelf.onShelf() ? "on_shelf" : c.getSerializedName());

    public record DisplayContext() implements SelectProperty<ItemDisplayContext> {
        static final Type<DisplayContext, ItemDisplayContext> TYPE = Type.create(MapCodec.unit(new DisplayContext()), DISPLAY_CONTEXT);

        @Override
        public ItemDisplayContext get(Ctx ctx) {
            return ctx.context;
        }

        @Override
        public Type<DisplayContext, ItemDisplayContext> type() {
            return TYPE;
        }
    }

    /** Native LocalTime: the real-world clock, formatted with an ICU pattern, refreshed once a second. */
    public static final class LocalTime implements SelectProperty<String> {
        private static final long UPDATE_INTERVAL_MS = TimeUnit.SECONDS.toMillis(1L);
        private static final Codec<String> TIME_ZONE = Codec.STRING.comapFlatMap(s -> {
            if (!IcuClock.available()) {
                return DataResult.success(s);
            }
            String zone = IcuClock.checkZone(s);
            return zone == null ? DataResult.error(() -> "Unknown timezone: " + s) : DataResult.success(zone);
        }, z -> z);
        private static final MapCodec<Data> DATA = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("pattern").forGetter(Data::format),
            Codec.STRING.optionalFieldOf("locale", "").forGetter(Data::localeId),
            TIME_ZONE.optionalFieldOf("time_zone").forGetter(Data::timeZone)).apply(i, Data::new));
        static final Type<LocalTime, String> TYPE = Type.create(DATA.flatXmap(LocalTime::create, t -> DataResult.success(t.data)), Codec.STRING);
        private final Data data;
        @Nullable private final Object format;
        private long nextUpdateTimeMs;
        private String lastResult = "";

        private LocalTime(Data data, @Nullable Object format) {
            this.data = data;
            this.format = format;
        }

        private static DataResult<LocalTime> create(Data data) {
            if (!IcuClock.available()) {
                // no ICU without a client: decoded, never formatted
                return DataResult.success(new LocalTime(data, null));
            }
            try {
                return DataResult.success(new LocalTime(data, IcuClock.create(data.format, data.localeId, data.timeZone)));
            } catch (Exception e) {
                return DataResult.error(() -> "Invalid time format '" + data.format + "': " + e.getMessage());
            }
        }

        @Override
        public String get(Ctx ctx) {
            long now = Util.getMillis();
            if (this.format != null && now > this.nextUpdateTimeMs) {
                this.lastResult = IcuClock.format(this.format);
                this.nextUpdateTimeMs = now + UPDATE_INTERVAL_MS;
            }
            return this.lastResult;
        }

        @Override
        public Type<LocalTime, String> type() {
            return TYPE;
        }

        private record Data(String format, String localeId, Optional<String> timeZone) {
        }
    }

    public record ContextEntityType() implements SelectProperty<ResourceKey<EntityType<?>>> {
        static final Type<ContextEntityType, ResourceKey<EntityType<?>>> TYPE = Type.create(MapCodec.unit(new ContextEntityType()),
            ResourceKey.codec(Registries.ENTITY_TYPE));

        @Override
        public ResourceKey<EntityType<?>> get(Ctx ctx) {
            return ctx.living == null ? null : ctx.living.getType().builtInRegistryHolder().unwrapKey().orElse(null);
        }

        @Override
        public Type<ContextEntityType, ResourceKey<EntityType<?>>> type() {
            return TYPE;
        }
    }

    public record ContextDimension() implements SelectProperty<ResourceKey<Level>> {
        static final Type<ContextDimension, ResourceKey<Level>> TYPE = Type.create(MapCodec.unit(new ContextDimension()),
            ResourceKey.codec(Registries.DIMENSION));

        @Override
        public ResourceKey<Level> get(Ctx ctx) {
            return ctx.level != null ? ctx.level.dimension() : null;
        }

        @Override
        public Type<ContextDimension, ResourceKey<Level>> type() {
            return TYPE;
        }
    }

    /** {@code component}: the value of a data component, compared with the case values decoded by that component's codec. */
    public record ComponentContents<T>(DataComponentType<T> componentType) implements SelectProperty<T> {
        @SuppressWarnings({"unchecked", "rawtypes"})
        static final Type<ComponentContents<?>, ?> TYPE = new Type(BuiltInRegistries.DATA_COMPONENT_TYPE.byNameCodec()
            .validate(t -> t.isTransient() ? DataResult.error(() -> "Component can't be serialized") : DataResult.success(t))
            .dispatchMap("component", s -> ((ComponentContents) ((Switch) s).property()).componentType,
                t -> componentSwitch((DataComponentType) t)));

        private static <T> MapCodec<Switch<ComponentContents<T>, T>> componentSwitch(DataComponentType<T> type) {
            return Type.casesField(type.codecOrThrow()).xmap(cases -> new Switch<>(new ComponentContents<>(type), cases), Switch::cases);
        }

        @Override
        public T get(Ctx ctx) {
            return ctx.stack.get(this.componentType);
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public Type<? extends SelectProperty<T>, T> type() {
            return (Type) TYPE;
        }
    }

    static {
        IDS.put("custom_model_data", CustomModelDataString.TYPE)
            .put("main_hand", MainHand.TYPE)
            .put("charge_type", Charge.TYPE)
            .put("trim_material", TrimMaterialProperty.TYPE)
            .put("block_state", ItemBlockState.TYPE)
            .put("display_context", DisplayContext.TYPE)
            .put("local_time", LocalTime.TYPE)
            .put("context_entity_type", ContextEntityType.TYPE)
            .put("context_dimension", ContextDimension.TYPE)
            .put("component", ComponentContents.TYPE);
    }
}
