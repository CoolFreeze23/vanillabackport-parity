package com.coolfreeze23.vbparity.systems.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Runs commands through the server's dispatcher with a source that records its messages. */
final class CommandRunner {
    final List<Component> messages = new ArrayList<>();
    final GameTestHelper helper;
    private ServerLevel level;
    private Vec3 position;

    CommandRunner(GameTestHelper helper) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.position = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
    }

    CommandRunner in(ServerLevel level, Vec3 position) {
        this.level = level;
        this.position = position;
        return this;
    }

    CommandSourceStack source() {
        CommandSource sink = new CommandSource() {
            @Override
            public void sendSystemMessage(Component component) {
                messages.add(component);
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        return new CommandSourceStack(sink, position, Vec2.ZERO, level, 4, "vbp-test", Component.literal("vbp-test"), level.getServer(), null);
    }

    /** The command's result; throws on a syntax or command error. */
    int run(String command) throws CommandSyntaxException {
        return level.getServer().getCommands().getDispatcher().execute(command, source());
    }

    /** Runs a command that must fail; returns the translation key of its error. */
    String fails(String command) {
        try {
            int result = run(command);
            throw new GameTestAssertException("'" + command + "' should fail, returned " + result);
        } catch (CommandSyntaxException e) {
            return key(e.getRawMessage() instanceof Component c ? c : Component.literal(e.getRawMessage().getString()));
        }
    }

    int ok(String command) {
        try {
            return run(command);
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("'" + command + "' failed: " + e.getMessage());
        }
    }

    boolean saw(String key) {
        return messages.stream().anyMatch(m -> containsKey(m, key));
    }

    static String key(Component component) {
        if (component.getContents() instanceof TranslatableContents t) {
            return t.getKey();
        }
        for (Component sibling : component.getSiblings()) {
            String k = key(sibling);
            if (!k.isEmpty()) {
                return k;
            }
        }
        return "";
    }

    static boolean containsKey(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents t) {
            if (t.getKey().equals(key)) {
                return true;
            }
            for (Object arg : t.getArgs()) {
                if (arg instanceof Component c && containsKey(c, key)) {
                    return true;
                }
            }
        }
        return component.getSiblings().stream().anyMatch(s -> containsKey(s, key));
    }

    static boolean unknownCommand(String key) {
        return key.startsWith("command.") || key.startsWith("argument.") || key.startsWith("parsing.");
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** Runs the body with a switch set, then puts the switch back. */
    static void with(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            body.run();
        } finally {
            sw.set(previous);
        }
    }
}
