package com.coolfreeze23.vbparity.rem.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogClick;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogNetwork;
import com.coolfreeze23.vbparity.systems.text.NativeClickEvent;
import com.coolfreeze23.vbparity.systems.text.NativeClickHooks;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Turns a text click event inside a dialog body into the dialog's click action (native
 * {@code DialogBodyHandlers.runActionOnParent} hands the text's {@code ClickEvent} to {@code DialogScreen.runAction}).
 * 1.21.1 click events and the add-on's native {@code show_dialog} / {@code custom} events map one to one; a
 * {@code show_dialog} naming a registry dialog asks the server, as the add-on does for chat clicks.
 */
public final class DialogTextClicks {
    private DialogTextClicks() {
    }

    public static Optional<DialogClick> toDialogClick(@Nullable ClickEvent event, Minecraft minecraft) {
        if (event == null) {
            return Optional.empty();
        }
        if (event instanceof NativeClickEvent n) {
            if (n.kind() == NativeClickEvent.Kind.CUSTOM) {
                return n.id() == null ? Optional.empty() : Optional.of(new DialogClick.Custom(n.id(), n.payload()));
            }
            if (n.dialog() instanceof CompoundTag inline && minecraft.getConnection() != null) {
                return DialogNetwork.decode(inline, minecraft.getConnection().registryAccess())
                    .resultOrPartial(error -> VBParity.LOG.warn("Failed to show dialog: {}", error))
                    .map(dialog -> (DialogClick) new DialogClick.ShowDialog(Holder.<Dialog>direct(dialog)));
            }
            NativeClickHooks.clientClick(n);
            return Optional.empty();
        }
        String value = event.getValue();
        return switch (event.getAction()) {
            case OPEN_URL -> {
                try {
                    yield Optional.of(new DialogClick.OpenUrl(new URI(value)));
                } catch (URISyntaxException e) {
                    yield Optional.empty();
                }
            }
            case OPEN_FILE -> Optional.of(new DialogClick.OpenFile(value));
            case RUN_COMMAND -> Optional.of(new DialogClick.RunCommand(value));
            case SUGGEST_COMMAND -> Optional.of(new DialogClick.SuggestCommand(value));
            case COPY_TO_CLIPBOARD -> Optional.of(new DialogClick.CopyToClipboard(value));
            case CHANGE_PAGE -> {
                try {
                    yield Optional.of(new DialogClick.ChangePage(Integer.parseInt(value)));
                } catch (NumberFormatException e) {
                    yield Optional.empty();
                }
            }
            default -> Optional.empty();
        };
    }
}
