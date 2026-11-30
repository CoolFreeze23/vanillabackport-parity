package com.coolfreeze23.vbparity.vui.chat;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import net.minecraft.client.gui.screens.ChatScreen;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 chat drafts (ChatComponent.Draft / saveAsDraft / createScreen, ChatScreen.ExitReason) for the 1.21.1
 * ChatScreen (switch native_screens; the "Save Chat Drafts" option from the options round):
 * <ul>
 * <li>A chat screen closed by something else (a death, another screen, a dimension change) keeps its text as the
 * draft; closed with Escape it keeps it only while Save Chat Drafts is on; sending it discards it.</li>
 * <li>Opening chat (T) restores any draft, opening a command (/) only a command draft. A restored draft is drawn in
 * grey italics until it is edited, and Backspace clears it at once.</li>
 * <li>A chat screen replaced by the level-loading screen comes back when that closes (ChatComponent
 * preserveCurrentChatScreen / restoreChatScreen).</li>
 * </ul>
 */
public final class ChatDrafts {
    private ChatDrafts() {
    }

    public static final int INTENTIONAL = 0;
    public static final int INTERRUPTED = 1;
    public static final int DONE = 2;

    /** Native ChatComponent.Draft. */
    public record Draft(String text, boolean command) {
    }

    @Nullable
    private static Draft latestDraft;
    @Nullable
    private static ChatScreen preservedScreen;

    public static boolean on() {
        return NativeScreens.on();
    }

    public static void saveAsDraft(String text) {
        latestDraft = new Draft(text, text.startsWith("/"));
    }

    public static void discardDraft() {
        latestDraft = null;
    }

    @Nullable
    public static Draft latestDraft() {
        return latestDraft;
    }

    /** Native ChatComponent.createScreen: the draft text if restorable for this chat method, else the prefix. */
    @Nullable
    public static String restorableDraft(boolean commandMethod) {
        Draft draft = latestDraft;
        if (draft == null) {
            return null;
        }
        // MESSAGE restores any draft, COMMAND only a command draft.
        return !commandMethod || draft.command() ? draft.text() : null;
    }

    /** Native ChatScreen.shouldDiscardDraft. */
    public static boolean shouldDiscardDraft(int exitReason) {
        return exitReason != INTERRUPTED && (exitReason != INTENTIONAL || !NativeOptions.SAVE_CHAT_DRAFTS.get());
    }

    public static void preserve(ChatScreen screen) {
        preservedScreen = screen;
    }

    @Nullable
    public static ChatScreen restore() {
        ChatScreen screen = preservedScreen;
        preservedScreen = null;
        return screen;
    }
}
