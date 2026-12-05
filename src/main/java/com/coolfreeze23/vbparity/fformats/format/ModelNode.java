package com.coolfreeze23.vbparity.fformats.format;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/**
 * Port of the current game's ItemModel.Unbaked types (ItemModels): the tree an item definition's "model" decodes to.
 * {@link #bake} composes every node's "transformation" into its leaves once (native ItemModel.Unbaked.bake), and
 * {@link #resolve} walks the tree for one stack (native ItemModel.update).
 */
public interface ModelNode {
    MapCodec<? extends ModelNode> type();

    /** Native bake: composes the parent transform with this node's. */
    void bake(Matrix4fc parent);

    /** Native update: appends this node's layers for the stack. */
    void resolve(Ctx ctx, Resolved out);

    /** Every block/item model id this tree needs baked (model leaves and special bases). */
    void collectModels(Consumer<ResourceLocation> out);

    FfCodecs.IdMapper<MapCodec<? extends ModelNode>> IDS = new FfCodecs.IdMapper<>();
    Codec<ModelNode> CODEC = Codec.lazyInitialized(() -> IDS.codec().dispatch(ModelNode::type, c -> c));

    static Matrix4f compose(Matrix4fc parent, Optional<Transformation> transform) {
        Matrix4f result = new Matrix4f(parent);
        transform.ifPresent(t -> result.mul(t.getMatrix()));
        return result;
    }

    static void missing(Matrix4fc transform, Resolved out) {
        out.layers.add(new Resolved.Layer(Resolved.Kind.MISSING, null, null, null, new Matrix4f(transform), new int[0], Resolved.Foil.NONE, null));
    }

    final class Empty implements ModelNode {
        static final MapCodec<Empty> CODEC = MapCodec.unit(Empty::new);

        @Override
        public MapCodec<Empty> type() {
            return CODEC;
        }

        @Override
        public void bake(Matrix4fc parent) {
        }

        @Override
        public void resolve(Ctx ctx, Resolved out) {
        }

        @Override
        public void collectModels(Consumer<ResourceLocation> out) {
        }
    }

    /** {@code minecraft:model}: a block/item model with optional tints (native CuboidItemModelWrapper). */
    final class Model implements ModelNode {
        static final MapCodec<Model> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("model").forGetter(m -> m.model),
            Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(m -> m.transformation),
            Tints.CODEC.listOf().optionalFieldOf("tints", List.of()).forGetter(m -> m.tints)).apply(i, Model::new));
        public final ResourceLocation model;
        final Optional<Transformation> transformation;
        public final List<Tints.Tint> tints;
        private Matrix4f transform = new Matrix4f();

        Model(ResourceLocation model, Optional<Transformation> transformation, List<Tints.Tint> tints) {
            this.model = model;
            this.transformation = transformation;
            this.tints = tints;
        }

        @Override
        public MapCodec<Model> type() {
            return CODEC;
        }

        @Override
        public void bake(Matrix4fc parent) {
            this.transform = compose(parent, this.transformation);
        }

        @Override
        public void resolve(Ctx ctx, Resolved out) {
            ItemStack stack = ctx.stack;
            Resolved.Foil foil = Resolved.Foil.NONE;
            if (stack.hasFoil()) {
                foil = stack.is(ItemTags.COMPASSES) || stack.is(Items.CLOCK) ? Resolved.Foil.SPECIAL : Resolved.Foil.STANDARD;
            }
            int[] tintValues = new int[this.tints.size()];
            for (int i = 0; i < tintValues.length; i++) {
                tintValues[i] = this.tints.get(i).calculate(stack, ctx.living);
            }
            out.layers.add(new Resolved.Layer(Resolved.Kind.MODEL, this.model, null, null, this.transform, tintValues, foil, null));
        }

        @Override
        public void collectModels(Consumer<ResourceLocation> out) {
            out.accept(this.model);
        }
    }

    final class Composite implements ModelNode {
        static final MapCodec<Composite> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ModelNode.CODEC.listOf().fieldOf("models").forGetter(c -> c.models),
            Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(c -> c.transformation)).apply(i, Composite::new));
        final List<ModelNode> models;
        final Optional<Transformation> transformation;

        Composite(List<ModelNode> models, Optional<Transformation> transformation) {
            this.models = models;
            this.transformation = transformation;
        }

        @Override
        public MapCodec<Composite> type() {
            return CODEC;
        }

        @Override
        public void bake(Matrix4fc parent) {
            Matrix4f child = compose(parent, this.transformation);
            for (ModelNode model : this.models) {
                model.bake(child);
            }
        }

        @Override
        public void resolve(Ctx ctx, Resolved out) {
            for (ModelNode model : this.models) {
                model.resolve(ctx, out);
            }
        }

        @Override
        public void collectModels(Consumer<ResourceLocation> out) {
            for (ModelNode model : this.models) {
                model.collectModels(out);
            }
        }
    }

    final class Condition implements ModelNode {
        static final MapCodec<Condition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(c -> c.transformation),
            Conditions.MAP_CODEC.forGetter(c -> c.property),
            ModelNode.CODEC.fieldOf("on_true").forGetter(c -> c.onTrue),
            ModelNode.CODEC.fieldOf("on_false").forGetter(c -> c.onFalse)).apply(i, Condition::new));
        final Optional<Transformation> transformation;
        final Conditions.Condition property;
        final ModelNode onTrue;
        final ModelNode onFalse;

        Condition(Optional<Transformation> transformation, Conditions.Condition property, ModelNode onTrue, ModelNode onFalse) {
            this.transformation = transformation;
            this.property = property;
            this.onTrue = onTrue;
            this.onFalse = onFalse;
        }

        @Override
        public MapCodec<Condition> type() {
            return CODEC;
        }

        @Override
        public void bake(Matrix4fc parent) {
            Matrix4f child = compose(parent, this.transformation);
            this.onTrue.bake(child);
            this.onFalse.bake(child);
        }

        @Override
        public void resolve(Ctx ctx, Resolved out) {
            (this.property.get(ctx) ? this.onTrue : this.onFalse).resolve(ctx, out);
        }

        @Override
        public void collectModels(Consumer<ResourceLocation> out) {
            this.onTrue.collectModels(out);
            this.onFalse.collectModels(out);
        }
    }

    final class Select implements ModelNode {
        static final MapCodec<Select> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(s -> s.transformation),
            Selects.Switch.MAP_CODEC.forGetter(s -> s.unbakedSwitch),
            ModelNode.CODEC.optionalFieldOf("fallback").forGetter(s -> s.fallback)).apply(i, Select::new));
        final Optional<Transformation> transformation;
        final Selects.Switch<?, ?> unbakedSwitch;
        final Optional<ModelNode> fallback;
        private final Map<Object, ModelNode> byValue = new HashMap<>();
        private Matrix4f missingTransform = new Matrix4f();

        Select(Optional<Transformation> transformation, Selects.Switch<?, ?> unbakedSwitch, Optional<ModelNode> fallback) {
            this.transformation = transformation;
            this.unbakedSwitch = unbakedSwitch;
            this.fallback = fallback;
            for (Selects.SwitchCase<?> c : unbakedSwitch.cases()) {
                for (Object value : c.values()) {
                    this.byValue.put(value, c.model());
                }
            }
        }

        @Override
        public MapCodec<Select> type() {
            return CODEC;
        }

        @Override
        public void bake(Matrix4fc parent) {
            Matrix4f child = compose(parent, this.transformation);
            this.missingTransform = child;
            for (Selects.SwitchCase<?> c : this.unbakedSwitch.cases()) {
                c.model().bake(child);
            }
            this.fallback.ifPresent(f -> f.bake(child));
        }

        @Override
        public void resolve(Ctx ctx, Resolved out) {
            Object value = this.unbakedSwitch.property().get(ctx);
            ModelNode node = value == null ? null : this.byValue.get(value);
            if (node == null) {
                node = this.fallback.orElse(null);
            }
            if (node == null) {
                missing(this.missingTransform, out);
            } else {
                node.resolve(ctx, out);
            }
        }

        @Override
        public void collectModels(Consumer<ResourceLocation> out) {
            for (Selects.SwitchCase<?> c : this.unbakedSwitch.cases()) {
                c.model().collectModels(out);
            }
            this.fallback.ifPresent(f -> f.collectModels(out));
        }
    }

    final class RangeDispatch implements ModelNode {
        record Entry(float threshold, ModelNode model) {
            static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.fieldOf("threshold").forGetter(Entry::threshold),
                ModelNode.CODEC.fieldOf("model").forGetter(Entry::model)).apply(i, Entry::new));
        }

        static final MapCodec<RangeDispatch> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(r -> r.transformation),
            Ranges.MAP_CODEC.forGetter(r -> r.property),
            Codec.FLOAT.optionalFieldOf("scale", 1.0F).forGetter(r -> r.scale),
            Entry.CODEC.listOf().fieldOf("entries").forGetter(r -> r.entries),
            ModelNode.CODEC.optionalFieldOf("fallback").forGetter(r -> r.fallback)).apply(i, RangeDispatch::new));
        final Optional<Transformation> transformation;
        final Ranges.RangeProperty property;
        final float scale;
        final List<Entry> entries;
        final Optional<ModelNode> fallback;
        private final float[] thresholds;
        private final ModelNode[] models;
        private Matrix4f missingTransform = new Matrix4f();

        RangeDispatch(Optional<Transformation> transformation, Ranges.RangeProperty property, float scale, List<Entry> entries,
                      Optional<ModelNode> fallback) {
            this.transformation = transformation;
            this.property = property;
            this.scale = scale;
            this.entries = entries;
            this.fallback = fallback;
            List<Entry> sorted = new ArrayList<>(entries);
            sorted.sort((a, b) -> Double.compare(a.threshold(), b.threshold()));
            this.thresholds = new float[sorted.size()];
            this.models = new ModelNode[sorted.size()];
            for (int n = 0; n < sorted.size(); n++) {
                this.thresholds[n] = sorted.get(n).threshold();
                this.models[n] = sorted.get(n).model();
            }
        }

        static int lastIndexLessOrEqual(float[] haystack, float needle) {
            if (haystack.length < 16) {
                for (int i = 0; i < haystack.length; i++) {
                    if (haystack[i] > needle) {
                        return i - 1;
                    }
                }
                return haystack.length - 1;
            }
            int index = Arrays.binarySearch(haystack, needle);
            return index < 0 ? ~index - 1 : index;
        }

        @Override
        public MapCodec<RangeDispatch> type() {
            return CODEC;
        }

        @Override
        public void bake(Matrix4fc parent) {
            Matrix4f child = compose(parent, this.transformation);
            this.missingTransform = child;
            for (ModelNode model : this.models) {
                model.bake(child);
            }
            this.fallback.ifPresent(f -> f.bake(child));
        }

        @Override
        public void resolve(Ctx ctx, Resolved out) {
            float value = this.property.get(ctx) * this.scale;
            ModelNode selected;
            if (Float.isNaN(value)) {
                selected = null;
            } else {
                int index = lastIndexLessOrEqual(this.thresholds, value);
                selected = index == -1 ? null : this.models[index];
            }
            if (selected == null) {
                selected = this.fallback.orElse(null);
            }
            if (selected == null) {
                missing(this.missingTransform, out);
            } else {
                selected.resolve(ctx, out);
            }
        }

        @Override
        public void collectModels(Consumer<ResourceLocation> out) {
            for (ModelNode model : this.models) {
                model.collectModels(out);
            }
            this.fallback.ifPresent(f -> f.collectModels(out));
        }
    }

    /** {@code minecraft:special}: a hard-coded renderer, with "base" giving the display transforms (native SpecialModelWrapper). */
    final class Special implements ModelNode {
        static final MapCodec<Special> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("base").forGetter(s -> s.base),
            Transformation.EXTENDED_CODEC.optionalFieldOf("transformation").forGetter(s -> s.transformation),
            Specials.CODEC.fieldOf("model").forGetter(s -> s.model)).apply(i, Special::new));
        public final ResourceLocation base;
        final Optional<Transformation> transformation;
        private final Specials.Special model;
        private Matrix4f transform = new Matrix4f();

        Special(ResourceLocation base, Optional<Transformation> transformation, Specials.Special model) {
            this.base = base;
            this.transformation = transformation;
            this.model = model;
        }

        public Specials.Special model() {
            return this.model;
        }

        @Override
        public MapCodec<Special> type() {
            return CODEC;
        }

        @Override
        public void bake(Matrix4fc parent) {
            this.transform = compose(parent, this.transformation);
        }

        @Override
        public void resolve(Ctx ctx, Resolved out) {
            Resolved.Foil foil = ctx.stack.hasFoil() ? Resolved.Foil.STANDARD : Resolved.Foil.NONE;
            out.layers.add(new Resolved.Layer(Resolved.Kind.SPECIAL, this.base, this, this.model.extractArgument(ctx.stack), this.transform,
                new int[0], foil, null));
        }

        @Override
        public void collectModels(Consumer<ResourceLocation> out) {
            out.accept(this.base);
        }
    }

    /** {@code minecraft:bundle/selected_item}: the layers of the bundle's selected item (native BundleSelectedItemSpecialRenderer). */
    final class BundleSelectedItem implements ModelNode {
        static final MapCodec<BundleSelectedItem> CODEC = MapCodec.unit(BundleSelectedItem::new);

        @Override
        public MapCodec<BundleSelectedItem> type() {
            return CODEC;
        }

        @Override
        public void bake(Matrix4fc parent) {
        }

        @Override
        public void resolve(Ctx ctx, Resolved out) {
            ItemStack selected = Bundles.selected(ctx.stack);
            if (selected.isEmpty()) {
                return;
            }
            ItemDefinition definition = ctx.lookup != null ? ctx.lookup.find(selected) : null;
            if (definition != null) {
                definition.model().resolve(ctx.withStack(selected), out);
            } else {
                out.layers.add(new Resolved.Layer(Resolved.Kind.LEGACY, null, null, null, new Matrix4f(), new int[0], Resolved.Foil.NONE, selected));
            }
        }

        @Override
        public void collectModels(Consumer<ResourceLocation> out) {
        }
    }

    /** Registers the native type ids; called once from ItemDefinition. */
    static void bootstrap() {
        if (IDS.contains(ResourceLocation.withDefaultNamespace("model"))) {
            return;
        }
        IDS.put("empty", Empty.CODEC)
            .put("model", Model.CODEC)
            .put("range_dispatch", RangeDispatch.CODEC)
            .put("special", Special.CODEC)
            .put("composite", Composite.CODEC)
            .put("bundle/selected_item", BundleSelectedItem.CODEC)
            .put("select", Select.CODEC)
            .put("condition", Condition.CODEC);
    }
}
