package com.coolfreeze23.vbparity.systems.command.dialog;

import com.coolfreeze23.vbparity.systems.command.dialog.DialogActions.Action;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogParts.DialogBody;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogParts.Input;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.RegistryFileCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

/**
 * Port of the current game's {@code net.minecraft.server.dialog.Dialog}: the data-driven {@code minecraft:dialog}
 * registry ({@code data/<namespace>/dialog/*.json}) with the native types {@code notice}, {@code confirmation},
 * {@code multi_action}, {@code server_links} and {@code dialog_list}, and the {@code minecraft:dialog} tags.
 */
public interface Dialog {
    ResourceKey<Registry<Dialog>> REGISTRY = ResourceKey.createRegistryKey(ResourceLocation.withDefaultNamespace("dialog"));
    TagKey<Dialog> PAUSE_SCREEN_ADDITIONS = TagKey.create(REGISTRY, ResourceLocation.withDefaultNamespace("pause_screen_additions"));
    TagKey<Dialog> QUICK_ACTIONS = TagKey.create(REGISTRY, ResourceLocation.withDefaultNamespace("quick_actions"));
    ResourceKey<Dialog> SERVER_LINKS = ResourceKey.create(REGISTRY, ResourceLocation.withDefaultNamespace("server_links"));
    ResourceKey<Dialog> CUSTOM_OPTIONS = ResourceKey.create(REGISTRY, ResourceLocation.withDefaultNamespace("custom_options"));
    ResourceKey<Dialog> QUICK_ACTIONS_DIALOG = ResourceKey.create(REGISTRY, ResourceLocation.withDefaultNamespace("quick_actions"));

    /** Native {@code BuiltInRegistries.DIALOG_TYPE}. */
    DialogCodecs.TypeRegistry<MapCodec<? extends Dialog>> TYPES = new DialogCodecs.TypeRegistry<>("dialog_type", map -> {
        DialogCodecs.reg(map, "notice", NoticeDialog.MAP_CODEC);
        DialogCodecs.reg(map, "server_links", ServerLinksDialog.MAP_CODEC);
        DialogCodecs.reg(map, "dialog_list", DialogListDialog.MAP_CODEC);
        DialogCodecs.reg(map, "multi_action", MultiActionDialog.MAP_CODEC);
        DialogCodecs.reg(map, "confirmation", ConfirmationDialog.MAP_CODEC);
    });

    Codec<Integer> WIDTH_CODEC = ExtraCodecs.intRange(1, 1024);
    Codec<Dialog> DIRECT_CODEC = DialogCodecs.depthGuarded(DialogCodecs.lazy(() -> TYPES.byNameCodec().dispatch(Dialog::codec, c -> c)), 16);
    Codec<net.minecraft.core.Holder<Dialog>> CODEC = RegistryFileCodec.create(REGISTRY, DIRECT_CODEC);
    Codec<HolderSet<Dialog>> LIST_CODEC = RegistryCodecs.homogeneousList(REGISTRY, DIRECT_CODEC);

    CommonDialogData common();

    MapCodec<? extends Dialog> codec();

    Optional<Action> onCancel();

    interface SimpleDialog extends Dialog {
        List<ActionButton> mainActions();
    }

    interface ButtonListDialog extends Dialog {
        int columns();

        Optional<ActionButton> exitAction();

        @Override
        default Optional<Action> onCancel() {
            return exitAction().flatMap(ActionButton::action);
        }
    }

    enum DialogAction implements StringRepresentable {
        CLOSE(0, "close"),
        NONE(1, "none"),
        WAIT_FOR_RESPONSE(2, "wait_for_response");

        public static final Codec<DialogAction> CODEC = StringRepresentable.fromEnum(DialogAction::values);
        private final int id;
        private final String name;

        DialogAction(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public int id() {
            return id;
        }

        public boolean willUnpause() {
            return this == CLOSE || this == WAIT_FOR_RESPONSE;
        }
    }

    record CommonDialogData(Component title, Optional<Component> externalTitle, boolean canCloseWithEscape, boolean pause,
                            DialogAction afterAction, List<DialogBody> body, List<Input> inputs) {
        public static final MapCodec<CommonDialogData> MAP_CODEC = RecordCodecBuilder.<CommonDialogData>mapCodec(
                i -> i.group(
                        ComponentSerialization.CODEC.fieldOf("title").forGetter(CommonDialogData::title),
                        ComponentSerialization.CODEC.optionalFieldOf("external_title").forGetter(CommonDialogData::externalTitle),
                        Codec.BOOL.optionalFieldOf("can_close_with_escape", true).forGetter(CommonDialogData::canCloseWithEscape),
                        Codec.BOOL.optionalFieldOf("pause", true).forGetter(CommonDialogData::pause),
                        DialogAction.CODEC.optionalFieldOf("after_action", DialogAction.CLOSE).forGetter(CommonDialogData::afterAction),
                        DialogBody.COMPACT_LIST_CODEC.optionalFieldOf("body", List.of()).forGetter(CommonDialogData::body),
                        Input.CODEC.listOf().optionalFieldOf("inputs", List.of()).forGetter(CommonDialogData::inputs))
                    .apply(i, CommonDialogData::new))
            .validate(data -> data.pause && !data.afterAction.willUnpause()
                ? DataResult.error(() -> "Dialogs that pause the game must use after_action values that unpause it after user action!")
                : DataResult.success(data));

        public Component computeExternalTitle() {
            return externalTitle.orElse(title);
        }
    }

    record CommonButtonData(Component label, Optional<Component> tooltip, int width) {
        public static final int DEFAULT_WIDTH = 150;
        public static final MapCodec<CommonButtonData> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    ComponentSerialization.CODEC.fieldOf("label").forGetter(CommonButtonData::label),
                    ComponentSerialization.CODEC.optionalFieldOf("tooltip").forGetter(CommonButtonData::tooltip),
                    WIDTH_CODEC.optionalFieldOf("width", 150).forGetter(CommonButtonData::width))
                .apply(i, CommonButtonData::new));

        public CommonButtonData(Component label, int width) {
            this(label, Optional.empty(), width);
        }
    }

    record ActionButton(CommonButtonData button, Optional<Action> action) {
        public static final Codec<ActionButton> CODEC = RecordCodecBuilder.create(
            i -> i.group(
                    CommonButtonData.MAP_CODEC.forGetter(ActionButton::button),
                    Action.CODEC.optionalFieldOf("action").forGetter(ActionButton::action))
                .apply(i, ActionButton::new));
    }

    record NoticeDialog(CommonDialogData common, ActionButton action) implements SimpleDialog {
        public static final ActionButton DEFAULT_ACTION = new ActionButton(new CommonButtonData(CommonComponents.GUI_OK, 150), Optional.empty());
        public static final MapCodec<NoticeDialog> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    CommonDialogData.MAP_CODEC.forGetter(NoticeDialog::common),
                    ActionButton.CODEC.optionalFieldOf("action", DEFAULT_ACTION).forGetter(NoticeDialog::action))
                .apply(i, NoticeDialog::new));

        @Override
        public MapCodec<NoticeDialog> codec() {
            return MAP_CODEC;
        }

        @Override
        public Optional<Action> onCancel() {
            return action.action();
        }

        @Override
        public List<ActionButton> mainActions() {
            return List.of(action);
        }
    }

    record ConfirmationDialog(CommonDialogData common, ActionButton yesButton, ActionButton noButton) implements SimpleDialog {
        public static final MapCodec<ConfirmationDialog> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    CommonDialogData.MAP_CODEC.forGetter(ConfirmationDialog::common),
                    ActionButton.CODEC.fieldOf("yes").forGetter(ConfirmationDialog::yesButton),
                    ActionButton.CODEC.fieldOf("no").forGetter(ConfirmationDialog::noButton))
                .apply(i, ConfirmationDialog::new));

        @Override
        public MapCodec<ConfirmationDialog> codec() {
            return MAP_CODEC;
        }

        @Override
        public Optional<Action> onCancel() {
            return noButton.action();
        }

        @Override
        public List<ActionButton> mainActions() {
            return List.of(yesButton, noButton);
        }
    }

    record MultiActionDialog(CommonDialogData common, List<ActionButton> actions, Optional<ActionButton> exitAction, int columns)
        implements ButtonListDialog {
        public static final MapCodec<MultiActionDialog> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    CommonDialogData.MAP_CODEC.forGetter(MultiActionDialog::common),
                    ExtraCodecs.nonEmptyList(ActionButton.CODEC.listOf()).fieldOf("actions").forGetter(MultiActionDialog::actions),
                    ActionButton.CODEC.optionalFieldOf("exit_action").forGetter(MultiActionDialog::exitAction),
                    ExtraCodecs.POSITIVE_INT.optionalFieldOf("columns", 2).forGetter(MultiActionDialog::columns))
                .apply(i, MultiActionDialog::new));

        @Override
        public MapCodec<MultiActionDialog> codec() {
            return MAP_CODEC;
        }
    }

    record ServerLinksDialog(CommonDialogData common, Optional<ActionButton> exitAction, int columns, int buttonWidth) implements ButtonListDialog {
        public static final MapCodec<ServerLinksDialog> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    CommonDialogData.MAP_CODEC.forGetter(ServerLinksDialog::common),
                    ActionButton.CODEC.optionalFieldOf("exit_action").forGetter(ServerLinksDialog::exitAction),
                    ExtraCodecs.POSITIVE_INT.optionalFieldOf("columns", 2).forGetter(ServerLinksDialog::columns),
                    WIDTH_CODEC.optionalFieldOf("button_width", 150).forGetter(ServerLinksDialog::buttonWidth))
                .apply(i, ServerLinksDialog::new));

        @Override
        public MapCodec<ServerLinksDialog> codec() {
            return MAP_CODEC;
        }
    }

    record DialogListDialog(CommonDialogData common, HolderSet<Dialog> dialogs, Optional<ActionButton> exitAction, int columns, int buttonWidth)
        implements ButtonListDialog {
        public static final MapCodec<DialogListDialog> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    CommonDialogData.MAP_CODEC.forGetter(DialogListDialog::common),
                    DialogCodecs.lazy(() -> LIST_CODEC).fieldOf("dialogs").forGetter(DialogListDialog::dialogs),
                    ActionButton.CODEC.optionalFieldOf("exit_action").forGetter(DialogListDialog::exitAction),
                    ExtraCodecs.POSITIVE_INT.optionalFieldOf("columns", 2).forGetter(DialogListDialog::columns),
                    WIDTH_CODEC.optionalFieldOf("button_width", 150).forGetter(DialogListDialog::buttonWidth))
                .apply(i, DialogListDialog::new));

        @Override
        public MapCodec<DialogListDialog> codec() {
            return MAP_CODEC;
        }
    }
}
