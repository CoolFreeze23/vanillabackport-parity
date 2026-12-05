package com.coolfreeze23.vbparity.fcmd;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.commands.arguments.selector.options.EntitySelectorOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Team;

/**
 * FIN-SERVER-01/02. The current game's selector {@code team=} and {@code type=} options. They wrap the 1.21.1 options
 * when they are registered (before the config loads), so each parse checks {@code native_selector_options} and falls
 * back to the 1.21.1 option when it is off.
 */
public final class NativeSelectorOptions {
    private NativeSelectorOptions() {
    }

    private static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_SELECTOR_OPTIONS);
    }

    public static EntitySelectorOptions.Modifier wrapModifier(String id, EntitySelectorOptions.Modifier original) {
        return switch (id) {
            case "team" -> parser -> {
                if (on()) {
                    team(parser);
                } else {
                    original.handle(parser);
                }
            };
            case "type" -> parser -> {
                if (on()) {
                    type(parser);
                } else {
                    original.handle(parser);
                }
            };
            default -> original;
        };
    }

    public static Predicate<EntitySelectorParser> wrapPredicate(String id, Predicate<EntitySelectorParser> original) {
        if ("type".equals(id)) {
            return parser -> on() ? state(parser).canParseAny() : original.test(parser);
        }
        return original;
    }

    private static TypeOptionState state(EntitySelectorParser parser) {
        return ((SelectorParserState) parser).vbp$typeOption();
    }

    private static CommandSyntaxException inapplicable(EntitySelectorParser parser, int start, String option) {
        parser.getReader().setCursor(start);
        return EntitySelectorOptions.ERROR_INAPPLICABLE_OPTION.createWithContext(parser.getReader(), option);
    }

    /** Native "team": any entity's team counts; NONE -> positive (single) or negative (multiple); negatives may repeat. */
    private static void team(EntitySelectorParser parser) throws CommandSyntaxException {
        StringReader reader = parser.getReader();
        int start = reader.getCursor();
        boolean inverted = parser.shouldInvertValue();
        String expected = reader.readUnquotedString();
        boolean allowed = inverted ? !parser.hasTeamEquals() : !parser.hasTeamEquals() && !parser.hasTeamNotEquals();
        if (!allowed) {
            throw inapplicable(parser, start, "team");
        }
        parser.addPredicate(e -> {
            Team current = e.getTeam();
            String currentName = current == null ? "" : current.getName();
            return currentName.equals(expected) != inverted;
        });
        if (inverted) {
            parser.setHasTeamNotEquals(true);
        } else {
            parser.setHasTeamEquals(true);
        }
    }

    private static void type(EntitySelectorParser parser) throws CommandSyntaxException {
        TypeOptionState state = state(parser);
        parser.setSuggestions((b, m) -> {
            if (state.canParseNegativeElement()) {
                SharedSuggestionProvider.suggestResource(BuiltInRegistries.ENTITY_TYPE.keySet(), b, String.valueOf('!'));
            }
            if (state.canParsePositiveElement()) {
                SharedSuggestionProvider.suggestResource(BuiltInRegistries.ENTITY_TYPE.keySet(), b);
            }
            if (state.canParseAnyTag()) {
                List<ResourceLocation> allowedTags = BuiltInRegistries.ENTITY_TYPE.getTagNames()
                    .map(TagKey::location)
                    .filter(state::canParseTag)
                    .toList();
                if (!allowedTags.isEmpty()) {
                    SharedSuggestionProvider.suggestResource(allowedTags, b, String.valueOf('#'));
                    SharedSuggestionProvider.suggestResource(allowedTags, b, "!#");
                }
            }
            return b.buildFuture();
        });
        StringReader reader = parser.getReader();
        int start = reader.getCursor();
        boolean inverted = parser.shouldInvertValue();
        if (parser.isTag()) {
            if (!state.canParseAnyTag()) {
                throw inapplicable(parser, start, "type");
            }
            ResourceLocation id = ResourceLocation.read(reader);
            if (!state.canParseTag(id)) {
                throw inapplicable(parser, start, "type");
            }
            TagKey<EntityType<?>> key = TagKey.create(Registries.ENTITY_TYPE, id);
            parser.addPredicate(e -> e.getType().is(key) != inverted);
            state.markParsedTag(id);
        } else {
            if (!state.canParseElement(inverted)) {
                throw inapplicable(parser, start, "type");
            }
            ResourceLocation id = ResourceLocation.read(reader);
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElseThrow(() -> {
                reader.setCursor(start);
                return EntitySelectorOptions.ERROR_ENTITY_TYPE_INVALID.createWithContext(reader, id.toString());
            });
            if (Objects.equals(EntityType.PLAYER, type) && !inverted) {
                parser.setIncludesEntities(false);
            }
            parser.addPredicate(e -> Objects.equals(type, e.getType()) != inverted);
            if (!inverted) {
                parser.limitToType(type);
            }
            state.markParsedElement(inverted);
        }
        if (inverted) {
            // 1.21.1 keeps this flag for its own "type" option; set it the same way so a switch flip mid-session stays consistent.
            parser.setTypeLimitedInversely();
        }
    }
}
