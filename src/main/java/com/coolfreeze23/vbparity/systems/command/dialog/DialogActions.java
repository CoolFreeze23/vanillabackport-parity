package com.coolfreeze23.vbparity.systems.command.dialog;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Maps;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** Native {@code net.minecraft.server.dialog.action}: the actions behind dialog buttons and their type registry. */
public final class DialogActions {
    private DialogActions() {
    }

    /** Native {@code BuiltInRegistries.DIALOG_ACTION_TYPE}. */
    public static final DialogCodecs.TypeRegistry<MapCodec<? extends Action>> TYPES = new DialogCodecs.TypeRegistry<>("dialog_action_type", map -> {
        StaticAction.wrappedCodecs().forEach((kind, codec) -> DialogCodecs.reg(map, kind.getSerializedName(), codec));
        DialogCodecs.reg(map, "dynamic/run_command", CommandTemplate.MAP_CODEC);
        DialogCodecs.reg(map, "dynamic/custom", CustomAll.MAP_CODEC);
    });

    public interface Action {
        Codec<Action> CODEC = TYPES.byNameCodec().dispatch(Action::codec, c -> c);

        MapCodec<? extends Action> codec();

        Optional<DialogClick> createAction(Map<String, ValueGetter> parameters);
    }

    public interface ValueGetter {
        String asTemplateSubstitution();

        Tag asTag();

        static Map<String, String> getAsTemplateSubstitutions(Map<String, ValueGetter> parameters) {
            return Maps.transformValues(parameters, ValueGetter::asTemplateSubstitution);
        }

        static ValueGetter of(String value) {
            return new ValueGetter() {
                public String asTemplateSubstitution() {
                    return value;
                }

                public Tag asTag() {
                    return StringTag.valueOf(value);
                }
            };
        }

        static ValueGetter of(Supplier<String> value) {
            return new ValueGetter() {
                public String asTemplateSubstitution() {
                    return value.get();
                }

                public Tag asTag() {
                    return StringTag.valueOf(value.get());
                }
            };
        }
    }

    /** Native {@code StaticAction}: a plain click event, one action type per server-allowed click action. */
    public record StaticAction(DialogClick value) implements Action {
        private static Map<DialogClick.Kind, MapCodec<StaticAction>> wrapped;

        static synchronized Map<DialogClick.Kind, MapCodec<StaticAction>> wrappedCodecs() {
            if (wrapped == null) {
                Map<DialogClick.Kind, MapCodec<StaticAction>> result = new EnumMap<>(DialogClick.Kind.class);
                for (DialogClick.Kind kind : DialogClick.Kind.values()) {
                    if (kind.isAllowedFromServer()) {
                        @SuppressWarnings("unchecked")
                        MapCodec<DialogClick> mapCodec = (MapCodec<DialogClick>) kind.valueCodec();
                        result.put(kind, mapCodec.xmap(StaticAction::new, StaticAction::value));
                    }
                }
                wrapped = Collections.unmodifiableMap(result);
            }
            return wrapped;
        }

        @Override
        public MapCodec<StaticAction> codec() {
            return wrappedCodecs().get(value.kind());
        }

        @Override
        public Optional<DialogClick> createAction(Map<String, ValueGetter> parameters) {
            return Optional.of(value);
        }
    }

    /** Native {@code CommandTemplate} ({@code dynamic/run_command}). */
    public record CommandTemplate(ParsedTemplate template) implements Action {
        public static final MapCodec<CommandTemplate> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(ParsedTemplate.CODEC.fieldOf("template").forGetter(CommandTemplate::template)).apply(i, CommandTemplate::new));

        @Override
        public MapCodec<CommandTemplate> codec() {
            return MAP_CODEC;
        }

        @Override
        public Optional<DialogClick> createAction(Map<String, ValueGetter> parameters) {
            String command = template.instantiate(ValueGetter.getAsTemplateSubstitutions(parameters));
            return Optional.of(new DialogClick.RunCommand(command));
        }
    }

    /** Native {@code CustomAll} ({@code dynamic/custom}). */
    public record CustomAll(ResourceLocation id, Optional<CompoundTag> additions) implements Action {
        public static final MapCodec<CustomAll> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    ResourceLocation.CODEC.fieldOf("id").forGetter(CustomAll::id),
                    CompoundTag.CODEC.optionalFieldOf("additions").forGetter(CustomAll::additions))
                .apply(i, CustomAll::new));

        @Override
        public MapCodec<CustomAll> codec() {
            return MAP_CODEC;
        }

        @Override
        public Optional<DialogClick> createAction(Map<String, ValueGetter> parameters) {
            CompoundTag tag = additions.map(CompoundTag::copy).orElseGet(CompoundTag::new);
            parameters.forEach((key, value) -> tag.put(key, value.asTag()));
            return Optional.of(new DialogClick.Custom(id, Optional.of(tag)));
        }
    }

    /** Native {@code ParsedTemplate}. */
    public static final class ParsedTemplate {
        public static final Codec<ParsedTemplate> CODEC = Codec.STRING.comapFlatMap(ParsedTemplate::parse, t -> t.raw);
        public static final Codec<String> VARIABLE_CODEC = Codec.STRING.validate(
            s -> StringTemplate.isValidVariableName(s) ? DataResult.success(s) : DataResult.error(() -> s + " is not a valid input name"));
        private final String raw;
        private final StringTemplate parsed;

        private ParsedTemplate(String raw, StringTemplate parsed) {
            this.raw = raw;
            this.parsed = parsed;
        }

        private static DataResult<ParsedTemplate> parse(String value) {
            StringTemplate template;
            try {
                template = StringTemplate.fromString(value);
            } catch (Exception e) {
                return DataResult.error(() -> "Failed to parse template " + value + ": " + e.getMessage());
            }
            return DataResult.success(new ParsedTemplate(value, template));
        }

        public String instantiate(Map<String, String> arguments) {
            List<String> values = parsed.variables().stream().map(k -> arguments.getOrDefault(k, "")).toList();
            return parsed.substitute(values);
        }

        public String raw() {
            return raw;
        }
    }

    /** Native {@code net.minecraft.commands.functions.StringTemplate}. */
    public record StringTemplate(List<String> segments, List<String> variables) {
        private static final int MAX_COMMAND_LENGTH = 2000000;

        public static StringTemplate fromString(String input) {
            ImmutableList.Builder<String> segments = ImmutableList.builder();
            ImmutableList.Builder<String> variables = ImmutableList.builder();
            int length = input.length();
            int start = 0;
            int index = input.indexOf('$');
            while (index != -1) {
                if (index != length - 1 && input.charAt(index + 1) == '(') {
                    segments.add(input.substring(start, index));
                    int variableEnd = input.indexOf(')', index + 1);
                    if (variableEnd == -1) {
                        throw new IllegalArgumentException("Unterminated macro variable");
                    }
                    String variable = input.substring(index + 2, variableEnd);
                    if (!isValidVariableName(variable)) {
                        throw new IllegalArgumentException("Invalid macro variable name '" + variable + "'");
                    }
                    variables.add(variable);
                    start = variableEnd + 1;
                    index = input.indexOf('$', start);
                } else {
                    index = input.indexOf('$', index + 1);
                }
            }
            if (start == 0) {
                throw new IllegalArgumentException("No variables in macro");
            }
            if (start != length) {
                segments.add(input.substring(start));
            }
            return new StringTemplate(segments.build(), variables.build());
        }

        public static boolean isValidVariableName(String variable) {
            for (int i = 0; i < variable.length(); i++) {
                char c = variable.charAt(i);
                if (!Character.isLetterOrDigit(c) && c != '_') {
                    return false;
                }
            }
            return true;
        }

        public String substitute(List<String> arguments) {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < variables.size(); i++) {
                builder.append(segments.get(i)).append(arguments.get(i));
                checkLength(builder);
            }
            if (segments.size() > variables.size()) {
                builder.append(segments.getLast());
            }
            checkLength(builder);
            return builder.toString();
        }

        private static void checkLength(StringBuilder builder) {
            if (builder.length() > MAX_COMMAND_LENGTH) {
                CharSequence truncated = builder.subSequence(0, Math.min(512, MAX_COMMAND_LENGTH));
                throw new IllegalStateException("Command too long: " + builder.length() + " characters, contents: " + truncated + "...");
            }
        }
    }
}
