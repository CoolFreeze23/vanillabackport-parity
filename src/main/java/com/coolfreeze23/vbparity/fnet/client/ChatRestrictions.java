package com.coolfreeze23.vbparity.fnet.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vui.screen.world.NativeChatAbilities;
import com.google.common.collect.MapMaker;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.Component;

/**
 * FIN-CLIENTUI-06: the current game's chat restrictions on the 1.21.1 chat. Every chat line remembers where it came from
 * (native {@code GuiMessageSource}: client, server or player), and the chat shows a line only when the native
 * {@code ChatAbilities} let the player receive that kind (client lines always). Hidden chat therefore still shows client
 * messages, the chat can be opened with a restriction prompt, and red hints say why typed text or commands will not be
 * sent.
 */
public final class ChatRestrictions {
    public static final int SYSTEM_CLIENT = 0;
    public static final int SYSTEM_SERVER = 1;
    public static final int PLAYER = 2;
    public static final Component COMMANDS_NOT_ALLOWED = Component.translatable("chat_screen.commands_not_allowed").withStyle(ChatFormatting.RED);
    public static final Component MESSAGES_NOT_ALLOWED = Component.translatable("chat_screen.messages_not_allowed").withStyle(ChatFormatting.RED);
    public static final Component RESTRICTED = Component.translatable("chat_screen.restricted").withStyle(ChatFormatting.RED, ChatFormatting.UNDERLINE);

    private static final Map<GuiMessage, Integer> SOURCES = new MapMaker().weakKeys().makeMap();
    /** The source of the chat line being added right now; anything not marked is a client message. */
    private static int current = SYSTEM_CLIENT;

    private ChatRestrictions() {
    }

    /** Implemented by {@code CommandSuggestions}: native {@code setRestrictions}. */
    public interface Suggestions {
        void vbp$setRestrictions(boolean messagesAllowed, boolean commandsAllowed);
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_CHAT_RESTRICTIONS);
    }

    public static NativeChatAbilities abilities() {
        return NativeChatAbilities.compute(Minecraft.getInstance());
    }

    public static void stamp(GuiMessage message) {
        SOURCES.put(message, current);
    }

    /** Runs an add with the given source; returns the supplier's result. */
    public static boolean withSource(int source, BooleanSupplier add) {
        int previous = current;
        current = source;
        try {
            return add.getAsBoolean();
        } finally {
            current = previous;
        }
    }

    public static void runWithSource(int source, Runnable add) {
        int previous = current;
        current = source;
        try {
            add.run();
        } finally {
            current = previous;
        }
    }

    /** Native {@code ChatAbilities.visibleMessagesFilter}; unmarked lines (deleted-message markers) count as server lines. */
    public static boolean visible(GuiMessage message) {
        if (!on()) {
            return true;
        }
        Integer source = SOURCES.get(message);
        int kind = source != null ? source : SYSTEM_SERVER;
        if (kind == SYSTEM_CLIENT) {
            return true;
        }
        NativeChatAbilities abilities = abilities();
        return kind == PLAYER ? abilities.receivePlayerMessages() : abilities.receiveSystemMessages();
    }

    /** Native {@code ChatListener}: a player message the player cannot receive is dropped (wrapped handler). */
    public static BooleanSupplier playerMessage(BooleanSupplier handler) {
        return () -> {
            if (on() && !abilities().receivePlayerMessages()) {
                return false;
            }
            return withSource(PLAYER, handler);
        };
    }

    /** Native {@code CommandSuggestions.hasMessageArguments}: the parsed command uses a message argument. */
    public static boolean hasMessageArguments(ParseResults<?> parse) {
        for (CommandContextBuilder<?> context = parse.getContext(); context != null; context = context.getChild()) {
            for (ParsedCommandNode<?> node : context.getNodes()) {
                if (node.getNode() instanceof ArgumentCommandNode<?, ?> argument && argument.getType() instanceof MessageArgument) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Where the restricted prompt was last drawn, in screen coordinates; null when it is not shown. */
    private static double[] prompt;

    public static void clearPrompt() {
        prompt = null;
    }

    public static void setPrompt(double left, double top, double right, double bottom) {
        prompt = new double[] {left, top, right, bottom};
    }

    /** Native GO_TO_RESTRICTIONS_SCREEN click target: the prompt's text. */
    public static boolean promptContains(double x, double y) {
        double[] box = prompt;
        return box != null && x >= box[0] && x < box[2] && y >= box[1] && y < box[3];
    }

    /** A key over every switch-relevant ability, so the chat refreshes its lines when one changes. */
    public static int abilitiesKey() {
        NativeChatAbilities abilities = abilities();
        return (abilities.receivePlayerMessages() ? 1 : 0) | (abilities.receiveSystemMessages() ? 2 : 0) | (on() ? 4 : 0);
    }
}
