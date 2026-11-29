package com.coolfreeze23.vbparity.systems.core;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameRules;

/**
 * SYS-16: {@code /gamerule} also answers to the current game's ids, unqualified and {@code minecraft:}-qualified, with the
 * current game's messages (which name the native id) and command results. The two inverted rules ({@code raids},
 * {@code elytra_movement_check}) set and report the native sense. The 1.21.1 literals stay as aliases.
 */
public final class NativeGameRuleCommand {
    private NativeGameRuleCommand() {
    }

    public static void addNativeLiterals(LiteralArgumentBuilder<CommandSourceStack> base) {
        Set<String> registered = new HashSet<>();
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public <T extends GameRules.Value<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
                registered.add(key.getId());
            }
        });
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public <T extends GameRules.Value<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
                String id = key.getId();
                GameRuleIds.Rename rename = GameRuleIds.byLegacy(id);
                if (rename != null && !registered.contains(rename.nativeId())) {
                    String nativeId = rename.nativeId();
                    base.then(build(nativeId, nativeId, key, type, rename.inverted()));
                    base.then(build("minecraft:" + nativeId, nativeId, key, type, rename.inverted()));
                } else if (GameRuleIds.NATIVE_IDS.contains(id)) {
                    base.then(build("minecraft:" + id, id, key, type, false));
                }
            }
        });
    }

    private static <T extends GameRules.Value<T>> LiteralArgumentBuilder<CommandSourceStack> build(
        String literal, String shownId, GameRules.Key<T> key, GameRules.Type<T> type, boolean inverted) {
        if (inverted) {
            @SuppressWarnings("unchecked")
            GameRules.Key<GameRules.BooleanValue> boolKey = (GameRules.Key<GameRules.BooleanValue>) (Object) key;
            return Commands.literal(literal)
                .executes(c -> queryInverted(c.getSource(), boolKey, shownId))
                .then(Commands.argument("value", BoolArgumentType.bool()).executes(c -> setInverted(c, boolKey, shownId)));
        }
        return Commands.literal(literal)
            .executes(c -> query(c.getSource(), key, shownId))
            .then(type.createArgument("value").executes(c -> set(c, key, shownId)));
    }

    static <T extends GameRules.Value<T>> int set(CommandContext<CommandSourceStack> context, GameRules.Key<T> key, String shownId) {
        CommandSourceStack source = context.getSource();
        T value = source.getServer().getGameRules().getRule(key);
        value.setFromArgument(context, "value");
        source.sendSuccess(() -> Component.translatable("commands.gamerule.set", shownId, value.toString()), true);
        return value.getCommandResult();
    }

    static <T extends GameRules.Value<T>> int query(CommandSourceStack source, GameRules.Key<T> key, String shownId) {
        T value = source.getServer().getGameRules().getRule(key);
        source.sendSuccess(() -> Component.translatable("commands.gamerule.query", shownId, value.toString()), false);
        return value.getCommandResult();
    }

    static int setInverted(CommandContext<CommandSourceStack> context, GameRules.Key<GameRules.BooleanValue> key, String shownId) {
        CommandSourceStack source = context.getSource();
        boolean nativeValue = BoolArgumentType.getBool(context, "value");
        source.getServer().getGameRules().getRule(key).set(!nativeValue, source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.gamerule.set", shownId, Boolean.toString(nativeValue)), true);
        return nativeValue ? 1 : 0;
    }

    static int queryInverted(CommandSourceStack source, GameRules.Key<GameRules.BooleanValue> key, String shownId) {
        boolean nativeValue = !source.getServer().getGameRules().getBoolean(key);
        source.sendSuccess(() -> Component.translatable("commands.gamerule.query", shownId, Boolean.toString(nativeValue)), false);
        return nativeValue ? 1 : 0;
    }
}
