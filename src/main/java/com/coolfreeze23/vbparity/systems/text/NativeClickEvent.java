package com.coolfreeze23.vbparity.systems.text;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-28. The current game's click actions that 1.21.1 has no action for: {@code show_dialog} (a dialog id or inline
 * dialog, kept as NBT) and {@code custom} (an id and an optional NBT payload). They round-trip through the text codec as
 * {@code click_event}. The 1.21.1 action is only a carrier: {@code change_page} with an empty value, which no 1.21.1
 * screen acts on (books ignore an unparsable page).
 */
public final class NativeClickEvent extends ClickEvent {
    public enum Kind {
        SHOW_DIALOG("show_dialog"),
        CUSTOM("custom");

        public final String id;

        Kind(String id) {
            this.id = id;
        }
    }

    private final Kind kind;
    @Nullable
    private final Tag dialog;
    @Nullable
    private final ResourceLocation id;
    private final Optional<Tag> payload;

    private NativeClickEvent(Kind kind, @Nullable Tag dialog, @Nullable ResourceLocation id, Optional<Tag> payload) {
        super(ClickEvent.Action.CHANGE_PAGE, "");
        this.kind = kind;
        this.dialog = dialog;
        this.id = id;
        this.payload = payload;
    }

    public static NativeClickEvent showDialog(Tag dialog) {
        return new NativeClickEvent(Kind.SHOW_DIALOG, dialog, null, Optional.empty());
    }

    public static NativeClickEvent custom(ResourceLocation id, Optional<Tag> payload) {
        return new NativeClickEvent(Kind.CUSTOM, null, id, payload);
    }

    public Kind kind() {
        return kind;
    }

    /** The dialog (a string id or an inline dialog compound) for {@link Kind#SHOW_DIALOG}. */
    @Nullable
    public Tag dialog() {
        return dialog;
    }

    @Nullable
    public ResourceLocation id() {
        return id;
    }

    public Optional<Tag> payload() {
        return payload;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof NativeClickEvent that && kind == that.kind && Objects.equals(dialog, that.dialog) && Objects.equals(id, that.id)
            && payload.equals(that.payload);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, dialog, id, payload);
    }

    @Override
    public String toString() {
        return kind == Kind.SHOW_DIALOG ? "ClickEvent{action=show_dialog, dialog=" + dialog + "}"
            : "ClickEvent{action=custom, id=" + id + ", payload=" + payload.orElse(null) + "}";
    }
}
