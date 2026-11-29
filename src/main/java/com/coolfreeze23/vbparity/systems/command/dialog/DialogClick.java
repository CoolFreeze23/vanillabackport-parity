package com.coolfreeze23.vbparity.systems.command.dialog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.net.URI;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * The current game's click events ({@code ClickEvent} of 26.2) with their per-action fields, as dialog actions use them:
 * {@code open_url {url}}, {@code open_file {path}}, {@code run_command {command}}, {@code suggest_command {command}},
 * {@code show_dialog {dialog}}, {@code change_page {page}}, {@code copy_to_clipboard {value}}, {@code custom {id, payload}}.
 */
public sealed interface DialogClick {
    /** Native {@code ExtraCodecs.NBT}. */
    Codec<Tag> NBT = ExtraCodecs.converter(net.minecraft.nbt.NbtOps.INSTANCE);

    Kind kind();

    enum Kind {
        OPEN_URL("open_url", true),
        OPEN_FILE("open_file", false),
        RUN_COMMAND("run_command", true),
        SUGGEST_COMMAND("suggest_command", true),
        SHOW_DIALOG("show_dialog", true),
        CHANGE_PAGE("change_page", true),
        COPY_TO_CLIPBOARD("copy_to_clipboard", true),
        CUSTOM("custom", true);

        private final String name;
        private final boolean allowFromServer;

        Kind(String name, boolean allowFromServer) {
            this.name = name;
            this.allowFromServer = allowFromServer;
        }

        public String getSerializedName() {
            return name;
        }

        public boolean isAllowedFromServer() {
            return allowFromServer;
        }

        public MapCodec<? extends DialogClick> valueCodec() {
            return switch (this) {
                case OPEN_URL -> OpenUrl.CODEC;
                case OPEN_FILE -> OpenFile.CODEC;
                case RUN_COMMAND -> RunCommand.CODEC;
                case SUGGEST_COMMAND -> SuggestCommand.CODEC;
                case SHOW_DIALOG -> ShowDialog.CODEC;
                case CHANGE_PAGE -> ChangePage.CODEC;
                case COPY_TO_CLIPBOARD -> CopyToClipboard.CODEC;
                case CUSTOM -> Custom.CODEC;
            };
        }
    }

    record OpenUrl(URI uri) implements DialogClick {
        public static final MapCodec<OpenUrl> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(DialogCodecs.UNTRUSTED_URI.fieldOf("url").forGetter(OpenUrl::uri)).apply(i, OpenUrl::new));

        public Kind kind() {
            return Kind.OPEN_URL;
        }
    }

    record OpenFile(String path) implements DialogClick {
        public static final MapCodec<OpenFile> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(Codec.STRING.fieldOf("path").forGetter(OpenFile::path)).apply(i, OpenFile::new));

        public Kind kind() {
            return Kind.OPEN_FILE;
        }
    }

    record RunCommand(String command) implements DialogClick {
        public static final MapCodec<RunCommand> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(DialogCodecs.CHAT_STRING.fieldOf("command").forGetter(RunCommand::command)).apply(i, RunCommand::new));

        public Kind kind() {
            return Kind.RUN_COMMAND;
        }
    }

    record SuggestCommand(String command) implements DialogClick {
        public static final MapCodec<SuggestCommand> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(DialogCodecs.CHAT_STRING.fieldOf("command").forGetter(SuggestCommand::command)).apply(i, SuggestCommand::new));

        public Kind kind() {
            return Kind.SUGGEST_COMMAND;
        }
    }

    record ShowDialog(Holder<Dialog> dialog) implements DialogClick {
        public static final MapCodec<ShowDialog> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(DialogCodecs.lazy(() -> Dialog.CODEC).fieldOf("dialog").forGetter(ShowDialog::dialog)).apply(i, ShowDialog::new));

        public Kind kind() {
            return Kind.SHOW_DIALOG;
        }
    }

    record ChangePage(int page) implements DialogClick {
        public static final MapCodec<ChangePage> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(ExtraCodecs.POSITIVE_INT.fieldOf("page").forGetter(ChangePage::page)).apply(i, ChangePage::new));

        public Kind kind() {
            return Kind.CHANGE_PAGE;
        }
    }

    record CopyToClipboard(String value) implements DialogClick {
        public static final MapCodec<CopyToClipboard> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(Codec.STRING.fieldOf("value").forGetter(CopyToClipboard::value)).apply(i, CopyToClipboard::new));

        public Kind kind() {
            return Kind.COPY_TO_CLIPBOARD;
        }
    }

    record Custom(ResourceLocation id, Optional<Tag> payload) implements DialogClick {
        public static final MapCodec<Custom> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    ResourceLocation.CODEC.fieldOf("id").forGetter(Custom::id),
                    NBT.optionalFieldOf("payload").forGetter(Custom::payload))
                .apply(i, Custom::new));

        public Kind kind() {
            return Kind.CUSTOM;
        }
    }
}
