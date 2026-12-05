package com.coolfreeze23.vbparity.fformats.format;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Port of the current game's ConditionalItemModelProperties (the "property" of a minecraft:condition item model). */
public final class Conditions {
    public interface Condition {
        boolean get(Ctx ctx);

        MapCodec<? extends Condition> type();
    }

    private static final FfCodecs.IdMapper<MapCodec<? extends Condition>> IDS = new FfCodecs.IdMapper<>();
    public static final MapCodec<Condition> MAP_CODEC;

    private Conditions() {
    }

    public record Broken() implements Condition {
        static final MapCodec<Broken> CODEC = MapCodec.unit(new Broken());

        @Override
        public boolean get(Ctx ctx) {
            ItemStack s = ctx.stack;
            return s.isDamageableItem() && s.getDamageValue() >= s.getMaxDamage() - 1;
        }

        @Override
        public MapCodec<Broken> type() {
            return CODEC;
        }
    }

    public record BundleHasSelectedItem() implements Condition {
        static final MapCodec<BundleHasSelectedItem> CODEC = MapCodec.unit(new BundleHasSelectedItem());

        @Override
        public boolean get(Ctx ctx) {
            return !Bundles.selected(ctx.stack).isEmpty();
        }

        @Override
        public MapCodec<BundleHasSelectedItem> type() {
            return CODEC;
        }
    }

    /** {@code component}: a component predicate ("predicate" names an item sub-predicate type or a component). */
    public record ComponentMatches(ResourceLocation predicateId, Object predicate) implements Condition {
        static final MapCodec<ComponentMatches> CODEC = ResourceLocation.CODEC.dispatchMap("predicate",
            ComponentMatches::predicateId, ComponentMatches::valueCodec);

        private static MapCodec<ComponentMatches> valueCodec(ResourceLocation id) {
            ItemSubPredicate.Type<?> sub = BuiltInRegistries.ITEM_SUB_PREDICATE_TYPE.get(id);
            if (sub != null) {
                return sub.codec().fieldOf("value").xmap(p -> new ComponentMatches(id, p), c -> cast(c.predicate()));
            }
            DataComponentType<?> component = BuiltInRegistries.DATA_COMPONENT_TYPE.get(id);
            if (component != null) {
                return Codec.PASSTHROUGH.fieldOf("value").xmap(v -> new ComponentMatches(id, component), c -> null);
            }
            return Codec.PASSTHROUGH.fieldOf("value").flatXmap(
                v -> DataResult.<ComponentMatches>error(() -> "Unknown component predicate: " + id),
                c -> DataResult.error(() -> "Unknown component predicate: " + id));
        }

        @SuppressWarnings("unchecked")
        private static <T> T cast(Object o) {
            return (T) o;
        }

        @Override
        public boolean get(Ctx ctx) {
            if (this.predicate instanceof ItemSubPredicate p) {
                return p.matches(ctx.stack);
            }
            return this.predicate instanceof DataComponentType<?> c && ctx.stack.has(c);
        }

        @Override
        public MapCodec<ComponentMatches> type() {
            return CODEC;
        }
    }

    public record CustomModelDataFlag(int index) implements Condition {
        static final MapCodec<CustomModelDataFlag> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("index", 0).forGetter(CustomModelDataFlag::index)).apply(i, CustomModelDataFlag::new));

        @Override
        public boolean get(Ctx ctx) {
            return Boolean.TRUE.equals(ModelData.flag(ctx.stack, this.index));
        }

        @Override
        public MapCodec<CustomModelDataFlag> type() {
            return CODEC;
        }
    }

    public record Damaged() implements Condition {
        static final MapCodec<Damaged> CODEC = MapCodec.unit(new Damaged());

        @Override
        public boolean get(Ctx ctx) {
            return ctx.stack.isDamaged();
        }

        @Override
        public MapCodec<Damaged> type() {
            return CODEC;
        }
    }

    public record ExtendedView() implements Condition {
        static final MapCodec<ExtendedView> CODEC = MapCodec.unit(new ExtendedView());

        @Override
        public boolean get(Ctx ctx) {
            return ctx.context == ItemDisplayContext.GUI && ClientBridge.get().shiftDown();
        }

        @Override
        public MapCodec<ExtendedView> type() {
            return CODEC;
        }
    }

    public record FishingRodCast() implements Condition {
        static final MapCodec<FishingRodCast> CODEC = MapCodec.unit(new FishingRodCast());

        @Override
        public boolean get(Ctx ctx) {
            return ClientBridge.get().fishingRodCast(ctx.stack, ctx.living);
        }

        @Override
        public MapCodec<FishingRodCast> type() {
            return CODEC;
        }
    }

    public record HasComponent(DataComponentType<?> componentType, boolean ignoreDefault) implements Condition {
        static final MapCodec<HasComponent> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BuiltInRegistries.DATA_COMPONENT_TYPE.byNameCodec().fieldOf("component").forGetter(HasComponent::componentType),
            Codec.BOOL.optionalFieldOf("ignore_default", false).forGetter(HasComponent::ignoreDefault)).apply(i, HasComponent::new));

        @Override
        public boolean get(Ctx ctx) {
            if (!this.ignoreDefault) {
                return ctx.stack.has(this.componentType);
            }
            if (ctx.stack.isEmpty()) {
                return false;
            }
            DataComponentPatch patch = ctx.stack.getComponentsPatch();
            return patch.get(this.componentType) != null;
        }

        @Override
        public MapCodec<HasComponent> type() {
            return CODEC;
        }
    }

    public record IsCarried() implements Condition {
        static final MapCodec<IsCarried> CODEC = MapCodec.unit(new IsCarried());

        @Override
        public boolean get(Ctx ctx) {
            return ClientBridge.get().isCarried(ctx.stack, ctx.living);
        }

        @Override
        public MapCodec<IsCarried> type() {
            return CODEC;
        }
    }

    public record IsKeybindDown(String keybind) implements Condition {
        static final Codec<String> KEYBIND = Codec.STRING.validate(id -> ClientBridge.get().keybindExists(id)
            ? DataResult.success(id) : DataResult.error(() -> "Invalid keybind: " + id));
        static final MapCodec<IsKeybindDown> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            KEYBIND.fieldOf("keybind").forGetter(IsKeybindDown::keybind)).apply(i, IsKeybindDown::new));

        @Override
        public boolean get(Ctx ctx) {
            return ClientBridge.get().keybindDown(this.keybind);
        }

        @Override
        public MapCodec<IsKeybindDown> type() {
            return CODEC;
        }
    }

    public record IsSelected() implements Condition {
        static final MapCodec<IsSelected> CODEC = MapCodec.unit(new IsSelected());

        @Override
        public boolean get(Ctx ctx) {
            return ClientBridge.get().isSelected(ctx.stack, ctx.living);
        }

        @Override
        public MapCodec<IsSelected> type() {
            return CODEC;
        }
    }

    public record IsUsingItem() implements Condition {
        static final MapCodec<IsUsingItem> CODEC = MapCodec.unit(new IsUsingItem());

        @Override
        public boolean get(Ctx ctx) {
            LivingEntity owner = ctx.living;
            return owner != null && owner.isUsingItem() && owner.getUseItem() == ctx.stack;
        }

        @Override
        public MapCodec<IsUsingItem> type() {
            return CODEC;
        }
    }

    public record IsViewEntity() implements Condition {
        static final MapCodec<IsViewEntity> CODEC = MapCodec.unit(new IsViewEntity());

        @Override
        public boolean get(Ctx ctx) {
            return ClientBridge.get().isViewEntity(ctx.living);
        }

        @Override
        public MapCodec<IsViewEntity> type() {
            return CODEC;
        }
    }

    static {
        IDS.put("custom_model_data", CustomModelDataFlag.CODEC)
            .put("using_item", IsUsingItem.CODEC)
            .put("broken", Broken.CODEC)
            .put("damaged", Damaged.CODEC)
            .put("fishing_rod/cast", FishingRodCast.CODEC)
            .put("has_component", HasComponent.CODEC)
            .put("bundle/has_selected_item", BundleHasSelectedItem.CODEC)
            .put("selected", IsSelected.CODEC)
            .put("carried", IsCarried.CODEC)
            .put("extended_view", ExtendedView.CODEC)
            .put("keybind_down", IsKeybindDown.CODEC)
            .put("view_entity", IsViewEntity.CODEC)
            .put("component", ComponentMatches.CODEC);
        MAP_CODEC = IDS.codec().dispatchMap("property", Condition::type, c -> c);
    }
}
