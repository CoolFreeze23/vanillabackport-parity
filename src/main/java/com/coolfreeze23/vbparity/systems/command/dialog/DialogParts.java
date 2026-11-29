package com.coolfreeze23.vbparity.systems.command.dialog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Native {@code net.minecraft.server.dialog.body} and {@code .input}: dialog bodies and input controls. */
public final class DialogParts {
    private DialogParts() {
    }

    // ---- bodies ----

    /** Native {@code BuiltInRegistries.DIALOG_BODY_TYPE}. */
    public static final DialogCodecs.TypeRegistry<MapCodec<? extends DialogBody>> BODY_TYPES = new DialogCodecs.TypeRegistry<>("dialog_body_type", map -> {
        DialogCodecs.reg(map, "item", ItemBody.MAP_CODEC);
        DialogCodecs.reg(map, "plain_message", PlainMessage.MAP_CODEC);
    });

    public interface DialogBody {
        Codec<DialogBody> DIALOG_BODY_CODEC = BODY_TYPES.byNameCodec().dispatch(DialogBody::mapCodec, c -> c);
        Codec<List<DialogBody>> COMPACT_LIST_CODEC = DialogCodecs.compactList(DIALOG_BODY_CODEC);

        MapCodec<? extends DialogBody> mapCodec();
    }

    /** Native {@code ItemStackTemplate.CODEC}: {@code {id, count 1-99 (1), components}} or a bare item id. */
    public static final Codec<ItemStack> ITEM_TEMPLATE_CODEC = Codec.withAlternative(
        RecordCodecBuilder.<ItemStack>create(i -> i.group(
                ItemStack.ITEM_NON_AIR_CODEC.fieldOf("id").forGetter(ItemStack::getItemHolder),
                ExtraCodecs.intRange(1, 99).optionalFieldOf("count", 1).forGetter(ItemStack::getCount),
                DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(ItemStack::getComponentsPatch))
            .apply(i, ItemStack::new)),
        ItemStack.ITEM_NON_AIR_CODEC, (Holder<Item> item) -> new ItemStack(item));

    public record PlainMessage(Component contents, int width) implements DialogBody {
        public static final int DEFAULT_WIDTH = 200;
        public static final MapCodec<PlainMessage> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    ComponentSerialization.CODEC.fieldOf("contents").forGetter(PlainMessage::contents),
                    Dialog.WIDTH_CODEC.optionalFieldOf("width", 200).forGetter(PlainMessage::width))
                .apply(i, PlainMessage::new));
        public static final Codec<PlainMessage> CODEC = Codec.withAlternative(
            MAP_CODEC.codec(), ComponentSerialization.CODEC, contents -> new PlainMessage(contents, 200));

        @Override
        public MapCodec<PlainMessage> mapCodec() {
            return MAP_CODEC;
        }
    }

    public record ItemBody(ItemStack item, Optional<PlainMessage> description, boolean showDecorations, boolean showTooltip, int width, int height)
        implements DialogBody {
        public static final MapCodec<ItemBody> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    ITEM_TEMPLATE_CODEC.fieldOf("item").forGetter(ItemBody::item),
                    PlainMessage.CODEC.optionalFieldOf("description").forGetter(ItemBody::description),
                    Codec.BOOL.optionalFieldOf("show_decorations", true).forGetter(ItemBody::showDecorations),
                    Codec.BOOL.optionalFieldOf("show_tooltip", true).forGetter(ItemBody::showTooltip),
                    ExtraCodecs.intRange(1, 256).optionalFieldOf("width", 16).forGetter(ItemBody::width),
                    ExtraCodecs.intRange(1, 256).optionalFieldOf("height", 16).forGetter(ItemBody::height))
                .apply(i, ItemBody::new));

        @Override
        public MapCodec<ItemBody> mapCodec() {
            return MAP_CODEC;
        }
    }

    // ---- inputs ----

    /** Native {@code BuiltInRegistries.INPUT_CONTROL_TYPE}. */
    public static final DialogCodecs.TypeRegistry<MapCodec<? extends InputControl>> INPUT_TYPES = new DialogCodecs.TypeRegistry<>("input_control_type", map -> {
        DialogCodecs.reg(map, "boolean", BooleanInput.MAP_CODEC);
        DialogCodecs.reg(map, "number_range", NumberRangeInput.MAP_CODEC);
        DialogCodecs.reg(map, "single_option", SingleOptionInput.MAP_CODEC);
        DialogCodecs.reg(map, "text", TextInput.MAP_CODEC);
    });

    public interface InputControl {
        MapCodec<InputControl> MAP_CODEC = INPUT_TYPES.byNameCodec().dispatchMap(InputControl::mapCodec, c -> c);

        MapCodec<? extends InputControl> mapCodec();
    }

    /** Native {@code net.minecraft.server.dialog.Input}. */
    public record Input(String key, InputControl control) {
        public static final Codec<Input> CODEC = RecordCodecBuilder.create(
            i -> i.group(
                    DialogActions.ParsedTemplate.VARIABLE_CODEC.fieldOf("key").forGetter(Input::key),
                    InputControl.MAP_CODEC.forGetter(Input::control))
                .apply(i, Input::new));
    }

    public record BooleanInput(Component label, boolean initial, String onTrue, String onFalse) implements InputControl {
        public static final MapCodec<BooleanInput> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    ComponentSerialization.CODEC.fieldOf("label").forGetter(BooleanInput::label),
                    Codec.BOOL.optionalFieldOf("initial", false).forGetter(BooleanInput::initial),
                    Codec.STRING.optionalFieldOf("on_true", "true").forGetter(BooleanInput::onTrue),
                    Codec.STRING.optionalFieldOf("on_false", "false").forGetter(BooleanInput::onFalse))
                .apply(i, BooleanInput::new));

        @Override
        public MapCodec<BooleanInput> mapCodec() {
            return MAP_CODEC;
        }
    }

    public record NumberRangeInput(int width, Component label, String labelFormat, RangeInfo rangeInfo) implements InputControl {
        public static final MapCodec<NumberRangeInput> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    Dialog.WIDTH_CODEC.optionalFieldOf("width", 200).forGetter(NumberRangeInput::width),
                    ComponentSerialization.CODEC.fieldOf("label").forGetter(NumberRangeInput::label),
                    Codec.STRING.optionalFieldOf("label_format", "options.generic_value").forGetter(NumberRangeInput::labelFormat),
                    RangeInfo.MAP_CODEC.forGetter(NumberRangeInput::rangeInfo))
                .apply(i, NumberRangeInput::new));

        @Override
        public MapCodec<NumberRangeInput> mapCodec() {
            return MAP_CODEC;
        }

        public Component computeLabel(String value) {
            return Component.translatable(labelFormat, label, value);
        }

        public record RangeInfo(float start, float end, Optional<Float> initial, Optional<Float> step) {
            public static final MapCodec<RangeInfo> MAP_CODEC = RecordCodecBuilder.<RangeInfo>mapCodec(
                    i -> i.group(
                            Codec.FLOAT.fieldOf("start").forGetter(RangeInfo::start),
                            Codec.FLOAT.fieldOf("end").forGetter(RangeInfo::end),
                            Codec.FLOAT.optionalFieldOf("initial").forGetter(RangeInfo::initial),
                            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("step").forGetter(RangeInfo::step))
                        .apply(i, RangeInfo::new))
                .validate(range -> {
                    if (range.initial.isPresent()) {
                        double initial = range.initial.get().floatValue();
                        double min = Math.min(range.start, range.end);
                        double max = Math.max(range.start, range.end);
                        if (initial < min || initial > max) {
                            return DataResult.error(() -> "Initial value " + initial + " is outside of range [" + min + ", " + max + "]");
                        }
                    }
                    return DataResult.success(range);
                });

            public float computeScaledValue(float sliderValue) {
                float valueInRange = Mth.lerp(sliderValue, start, end);
                if (step.isEmpty()) {
                    return valueInRange;
                }
                float stepSize = step.get();
                float initialValue = initialScaledValue();
                float deltaToInitial = valueInRange - initialValue;
                int stepsOutsideInitial = Math.round(deltaToInitial / stepSize);
                float result = initialValue + stepsOutsideInitial * stepSize;
                if (!isOutOfRange(result)) {
                    return result;
                }
                int oneStepLess = stepsOutsideInitial - Mth.sign(stepsOutsideInitial);
                return initialValue + oneStepLess * stepSize;
            }

            private boolean isOutOfRange(float scaledValue) {
                float sliderPos = scaledValueToSlider(scaledValue);
                return sliderPos < 0.0 || sliderPos > 1.0;
            }

            private float initialScaledValue() {
                return initial.isPresent() ? initial.get() : (start + end) / 2.0F;
            }

            public float initialSliderValue() {
                return scaledValueToSlider(initialScaledValue());
            }

            private float scaledValueToSlider(float value) {
                return start == end ? 0.5F : Mth.inverseLerp(value, start, end);
            }
        }
    }

    public record SingleOptionInput(int width, List<Entry> entries, Component label, boolean labelVisible) implements InputControl {
        public static final MapCodec<SingleOptionInput> MAP_CODEC = RecordCodecBuilder.<SingleOptionInput>mapCodec(
                i -> i.group(
                        Dialog.WIDTH_CODEC.optionalFieldOf("width", 200).forGetter(SingleOptionInput::width),
                        ExtraCodecs.nonEmptyList(Entry.CODEC.listOf()).fieldOf("options").forGetter(SingleOptionInput::entries),
                        ComponentSerialization.CODEC.fieldOf("label").forGetter(SingleOptionInput::label),
                        Codec.BOOL.optionalFieldOf("label_visible", true).forGetter(SingleOptionInput::labelVisible))
                    .apply(i, SingleOptionInput::new))
            .validate(o -> {
                long initialCount = o.entries.stream().filter(Entry::initial).count();
                return initialCount > 1L ? DataResult.error(() -> "Multiple initial values") : DataResult.success(o);
            });

        @Override
        public MapCodec<SingleOptionInput> mapCodec() {
            return MAP_CODEC;
        }

        public Optional<Entry> initial() {
            return entries.stream().filter(Entry::initial).findFirst();
        }

        public record Entry(String id, Optional<Component> display, boolean initial) {
            public static final Codec<Entry> FULL_CODEC = RecordCodecBuilder.create(
                i -> i.group(
                        Codec.STRING.fieldOf("id").forGetter(Entry::id),
                        ComponentSerialization.CODEC.optionalFieldOf("display").forGetter(Entry::display),
                        Codec.BOOL.optionalFieldOf("initial", false).forGetter(Entry::initial))
                    .apply(i, Entry::new));
            public static final Codec<Entry> CODEC = Codec.withAlternative(FULL_CODEC, Codec.STRING, id -> new Entry(id, Optional.empty(), false));

            public Component displayOrDefault() {
                return display.orElseGet(() -> Component.literal(id));
            }
        }
    }

    public record TextInput(int width, Component label, boolean labelVisible, String initial, int maxLength, Optional<MultilineOptions> multiline)
        implements InputControl {
        public static final MapCodec<TextInput> MAP_CODEC = RecordCodecBuilder.<TextInput>mapCodec(
                i -> i.group(
                        Dialog.WIDTH_CODEC.optionalFieldOf("width", 200).forGetter(TextInput::width),
                        ComponentSerialization.CODEC.fieldOf("label").forGetter(TextInput::label),
                        Codec.BOOL.optionalFieldOf("label_visible", true).forGetter(TextInput::labelVisible),
                        Codec.STRING.optionalFieldOf("initial", "").forGetter(TextInput::initial),
                        ExtraCodecs.POSITIVE_INT.optionalFieldOf("max_length", 32).forGetter(TextInput::maxLength),
                        MultilineOptions.CODEC.optionalFieldOf("multiline").forGetter(TextInput::multiline))
                    .apply(i, TextInput::new))
            .validate(o -> o.initial.length() > o.maxLength() ? DataResult.error(() -> "Default text length exceeds allowed size") : DataResult.success(o));

        @Override
        public MapCodec<TextInput> mapCodec() {
            return MAP_CODEC;
        }

        public record MultilineOptions(Optional<Integer> maxLines, Optional<Integer> height) {
            public static final int MAX_HEIGHT = 512;
            public static final Codec<MultilineOptions> CODEC = RecordCodecBuilder.create(
                i -> i.group(
                        ExtraCodecs.POSITIVE_INT.optionalFieldOf("max_lines").forGetter(MultilineOptions::maxLines),
                        ExtraCodecs.intRange(1, 512).optionalFieldOf("height").forGetter(MultilineOptions::height))
                    .apply(i, MultilineOptions::new));
        }
    }
}
