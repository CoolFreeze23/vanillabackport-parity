package com.coolfreeze23.vbparity.systems.text;

import com.coolfreeze23.vbparity.VBParity;
import com.mojang.serialization.DataResult;
import java.util.Optional;
import net.minecraft.ResourceLocationException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * SYS-28. Where the current game's {@code show_dialog} and {@code custom} click actions go. A dialog system (the dialog
 * registry and command) installs its handlers here; without one, dialog clicks do nothing, as on a server whose dialog
 * cannot be resolved. Custom clicks only reach the server's {@code handleCustomClickAction}, which natively just logs.
 */
public final class NativeClickHooks {
    /** Checks a {@code dialog} value of a {@code show_dialog} click (a dialog id or an inline dialog). */
    public interface DialogValidator {
        DataResult<Tag> validate(Tag dialog);
    }

    /** Server side: opens a dialog for a player (sign clicks). */
    public interface ServerDialogOpener {
        void open(ServerPlayer player, Tag dialog);
    }

    /** Server side: native {@code MinecraftServer.handleCustomClickAction}. */
    public interface CustomClickHandler {
        void handle(MinecraftServer server, ResourceLocation id, Optional<Tag> payload);
    }

    /** Client side: a click on a show_dialog or custom event in a screen. */
    public interface ClientClickHandler {
        void click(NativeClickEvent event);
    }

    private static volatile DialogValidator dialogValidator = NativeClickHooks::defaultValidate;
    private static volatile ServerDialogOpener serverDialogOpener = (player, dialog) -> {
    };
    private static volatile CustomClickHandler customClickHandler =
        (server, id, payload) -> VBParity.LOG.debug("Received custom click action {} with payload {}", id, payload.orElse(null));
    private static volatile ClientClickHandler clientClickHandler = event -> {
    };

    private NativeClickHooks() {
    }

    private static DataResult<Tag> defaultValidate(Tag dialog) {
        if (dialog instanceof CompoundTag) {
            return DataResult.success(dialog);
        }
        if (dialog instanceof StringTag string) {
            try {
                ResourceLocation.parse(string.getAsString());
                return DataResult.success(dialog);
            } catch (ResourceLocationException e) {
                return DataResult.error(e::getMessage);
            }
        }
        return DataResult.error(() -> "Not a dialog: " + dialog);
    }

    /** Installs a handler; returns the previous one. */
    public static DialogValidator setDialogValidator(DialogValidator validator) {
        DialogValidator previous = dialogValidator;
        dialogValidator = validator;
        return previous;
    }

    /** Installs a handler; returns the previous one. */
    public static ServerDialogOpener setServerDialogOpener(ServerDialogOpener opener) {
        ServerDialogOpener previous = serverDialogOpener;
        serverDialogOpener = opener;
        return previous;
    }

    /** Installs a handler; returns the previous one. */
    public static CustomClickHandler setCustomClickHandler(CustomClickHandler handler) {
        CustomClickHandler previous = customClickHandler;
        customClickHandler = handler;
        return previous;
    }

    /** Installs a handler; returns the previous one. */
    public static ClientClickHandler setClientClickHandler(ClientClickHandler handler) {
        ClientClickHandler previous = clientClickHandler;
        clientClickHandler = handler;
        return previous;
    }

    public static DataResult<Tag> validateDialog(Tag dialog) {
        return dialogValidator.validate(dialog);
    }

    public static void openDialog(ServerPlayer player, Tag dialog) {
        serverDialogOpener.open(player, dialog);
    }

    public static void customClick(MinecraftServer server, ResourceLocation id, Optional<Tag> payload) {
        customClickHandler.handle(server, id, payload);
    }

    public static void clientClick(NativeClickEvent event) {
        clientClickHandler.click(event);
    }
}
