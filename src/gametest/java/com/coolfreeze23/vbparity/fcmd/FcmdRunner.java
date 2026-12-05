package com.coolfreeze23.vbparity.fcmd;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Runs commands through the server's dispatcher with a source that records its messages. */
final class FcmdRunner {
    final List<Component> messages = new ArrayList<>();
    private final ServerLevel level;
    private final Vec3 position;

    FcmdRunner(GameTestHelper helper) {
        this(helper.getLevel(), helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
    }

    FcmdRunner(ServerLevel level, Vec3 position) {
        this.level = level;
        this.position = position;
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
        return new CommandSourceStack(sink, position, Vec2.ZERO, level, 4, "vbp-fcmd", Component.literal("vbp-fcmd"), level.getServer(), null);
    }

    int run(String command) throws CommandSyntaxException {
        return level.getServer().getCommands().getDispatcher().execute(command, source());
    }

    /** True when the whole command line parses (every argument accepted). */
    boolean parses(String command) {
        ParseResults<CommandSourceStack> parse = level.getServer().getCommands().getDispatcher().parse(command, source());
        return parse.getExceptions().isEmpty() && !parse.getReader().canRead() && parse.getContext().getCommand() != null;
    }

    int ok(String command) {
        try {
            return run(command);
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("'" + command + "' failed: " + e.getMessage());
        }
    }

    CommandSyntaxException error(String command) {
        try {
            int result = run(command);
            throw new GameTestAssertException("'" + command + "' should fail, returned " + result);
        } catch (CommandSyntaxException e) {
            return e;
        }
    }

    String fails(String command) {
        return key(error(command));
    }

    void quiet(String command) {
        try {
            run(command);
        } catch (CommandSyntaxException ignored) {
            // cleanup command: nothing to undo
        }
    }

    /** Translation arguments of every recorded message with this key. */
    List<Object[]> args(String key) {
        List<Object[]> out = new ArrayList<>();
        for (Component m : messages) {
            if (m.getContents() instanceof TranslatableContents t && t.getKey().equals(key)) {
                out.add(t.getArgs());
            }
        }
        return out;
    }

    static String key(CommandSyntaxException e) {
        return e.getRawMessage() instanceof Component c && c.getContents() instanceof TranslatableContents t ? t.getKey() : "";
    }

    static Object[] args(CommandSyntaxException e) {
        return e.getRawMessage() instanceof Component c && c.getContents() instanceof TranslatableContents t ? t.getArgs() : new Object[0];
    }

    static String key(Object component) {
        return component instanceof Component c && c.getContents() instanceof TranslatableContents t ? t.getKey() : "";
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static void with(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            body.run();
        } finally {
            sw.set(previous);
        }
    }

    /** A mock server player with its own name (GameTestHelper's mocks all share one name). */
    static ServerPlayer player(GameTestHelper helper, String name) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    static void remove(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }
}
