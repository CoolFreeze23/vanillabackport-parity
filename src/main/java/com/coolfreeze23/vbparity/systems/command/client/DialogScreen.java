package com.coolfreeze23.vbparity.systems.command.client;

import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogActions;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogClick;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogNetwork;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogParts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.CommonLayouts;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.ServerLinks;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import com.coolfreeze23.vbparity.rem.client.DialogTextClicks;
import com.coolfreeze23.vbparity.rem.client.DialogTextWidget;
import com.coolfreeze23.vbparity.rem.client.DialogWarningScreen;
import com.coolfreeze23.vbparity.rem.client.ScrollableBodyLayout;
import org.jetbrains.annotations.Nullable;

/**
 * Client screen for a dialog, after native {@code DialogScreen} and its subclasses ({@code SimpleDialogScreen},
 * {@code MultiButtonDialogScreen}, {@code ServerLinksDialogScreen}, {@code DialogListDialogScreen}): title header,
 * body elements and inputs, a button list in columns, footer buttons, and the after-action rules.
 */
public class DialogScreen extends Screen {
    @Nullable
    private final Screen previousScreen;
    private final Dialog dialog;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private final Map<String, DialogActions.ValueGetter> valueGetters = new HashMap<>();
    private Supplier<Optional<DialogClick>> onClose = Optional::empty;
    @Nullable
    private ScrollableBodyLayout bodyScroll;
    private Button warningButton;

    public DialogScreen(@Nullable Screen previousScreen, Dialog dialog) {
        super(dialog.common().title());
        this.previousScreen = previousScreen;
        this.dialog = dialog;
    }

    @Nullable
    public Screen previousScreen() {
        return previousScreen;
    }

    @Override
    protected void init() {
        super.init();
        valueGetters.clear();
        // Native: the custom-screen warning button next to the title, reached last by Tab.
        warningButton = DialogWarningScreen.createButton(minecraft, this);
        warningButton.setTabOrderGroup(-10);
        LinearLayout header = LinearLayout.horizontal().spacing(10);
        header.defaultCellSetting().alignHorizontallyCenter().alignVerticallyMiddle();
        header.addChild(new StringWidget(title, font));
        header.addChild(warningButton);
        layout.addToHeader(header);
        LinearLayout body = LinearLayout.vertical().spacing(10);
        body.defaultCellSetting().alignHorizontallyCenter();
        for (DialogParts.DialogBody part : dialog.common().body()) {
            LayoutElement element = createBody(part);
            if (element != null) {
                body.addChild(element);
            }
        }
        for (DialogParts.Input input : dialog.common().inputs()) {
            body.addChild(createInput(input));
        }
        if (dialog instanceof Dialog.ButtonListDialog list) {
            List<Button> buttons = listActions(list).stream().map(b -> createActionButton(b)).toList();
            body.addChild(packControlsIntoColumns(buttons, list.columns()));
        }
        // Native: a long body scrolls inside the space between the header and the footer.
        bodyScroll = new ScrollableBodyLayout(minecraft, body, layout.getContentHeight());
        layout.addToContents(bodyScroll);
        if (dialog instanceof Dialog.SimpleDialog simple) {
            LinearLayout footer = LinearLayout.horizontal().spacing(8);
            for (Dialog.ActionButton button : simple.mainActions()) {
                footer.addChild(createActionButton(button));
            }
            layout.addToFooter(footer);
        } else if (dialog instanceof Dialog.ButtonListDialog list) {
            list.exitAction().ifPresentOrElse(exit -> layout.addToFooter(createActionButton(exit)), () -> layout.setFooterHeight(5));
        }
        onClose = bindAction(dialog.onCancel());
        layout.visitWidgets(widget -> {
            if (widget != warningButton) {
                addRenderableWidget(widget);
            }
        });
        addRenderableWidget(warningButton);
        repositionElements();
    }

    @Override
    protected void repositionElements() {
        if (bodyScroll != null) {
            bodyScroll.arrangeElements();
            bodyScroll.setMaxHeight(layout.getContentHeight());
        }
        layout.arrangeElements();
        makeSureWarningButtonIsInBounds();
    }

    /** Native: a warning button pushed off screen moves to the top right corner. */
    private void makeSureWarningButtonIsInBounds() {
        if (warningButton == null) {
            return;
        }
        int x = warningButton.getX();
        int y = warningButton.getY();
        int size = DialogWarningScreen.WARNING_BUTTON_SIZE;
        if (x < 0 || y < 0 || x > width - size || y > height - size) {
            warningButton.setX(Math.max(0, width - 40));
            warningButton.setY(Math.min(5, height));
        }
    }

    private List<Dialog.ActionButton> listActions(Dialog.ButtonListDialog list) {
        List<Dialog.ActionButton> result = new ArrayList<>();
        if (list instanceof Dialog.MultiActionDialog multi) {
            result.addAll(multi.actions());
        } else if (list instanceof Dialog.ServerLinksDialog links) {
            ServerLinks serverLinks = minecraft.getConnection() != null ? minecraft.getConnection().serverLinks() : ServerLinks.EMPTY;
            for (ServerLinks.Entry entry : serverLinks.entries()) {
                result.add(new Dialog.ActionButton(new Dialog.CommonButtonData(entry.displayName(), links.buttonWidth()),
                    Optional.of(new DialogActions.StaticAction(new DialogClick.OpenUrl(entry.link())))));
            }
        } else if (list instanceof Dialog.DialogListDialog dialogs) {
            for (Holder<Dialog> sub : dialogs.dialogs()) {
                result.add(new Dialog.ActionButton(new Dialog.CommonButtonData(sub.value().common().computeExternalTitle(), dialogs.buttonWidth()),
                    Optional.of(new DialogActions.StaticAction(new DialogClick.ShowDialog(sub)))));
            }
        }
        return result;
    }

    private static LayoutElement packControlsIntoColumns(List<? extends LayoutElement> controls, int columns) {
        GridLayout grid = new GridLayout();
        grid.defaultCellSetting().alignHorizontallyCenter();
        grid.columnSpacing(2).rowSpacing(2);
        int count = controls.size();
        int lastFullRow = count / columns;
        int countInFullRows = lastFullRow * columns;
        for (int i = 0; i < countInFullRows; i++) {
            grid.addChild(controls.get(i), i / columns, i % columns);
        }
        if (count != countInFullRows) {
            LinearLayout lastRow = LinearLayout.horizontal().spacing(2);
            lastRow.defaultCellSetting().alignHorizontallyCenter();
            for (int i = countInFullRows; i < count; i++) {
                lastRow.addChild(controls.get(i));
            }
            grid.addChild(lastRow, lastFullRow, 0, 1, columns);
        }
        return grid;
    }

    private Button createActionButton(Dialog.ActionButton actionButton) {
        Supplier<Optional<DialogClick>> action = bindAction(actionButton.action());
        Dialog.CommonButtonData data = actionButton.button();
        Button.Builder builder = Button.builder(data.label(), b -> runAction(action.get())).width(data.width());
        data.tooltip().ifPresent(t -> builder.tooltip(Tooltip.create(t)));
        return builder.build();
    }

    private Supplier<Optional<DialogClick>> bindAction(Optional<DialogActions.Action> action) {
        if (action.isEmpty()) {
            return Optional::empty;
        }
        DialogActions.Action a = action.get();
        return () -> a.createAction(valueGetters);
    }

    @Nullable
    private LayoutElement createBody(DialogParts.DialogBody part) {
        if (part instanceof DialogParts.PlainMessage message) {
            return new DialogTextWidget(message.contents(), font, message.width(), this::runStyleClick);
        }
        if (part instanceof DialogParts.ItemBody item) {
            LinearLayout row = LinearLayout.horizontal().spacing(2);
            row.defaultCellSetting().alignVerticallyMiddle();
            row.addChild(new ItemWidget(item, CommonComponents.EMPTY));
            if (item.description().isEmpty()) {
                return new ItemWidget(item);
            }
            DialogParts.PlainMessage d = item.description().get();
            row.addChild(new DialogTextWidget(d.contents(), font, d.width(), this::runStyleClick));
            return row;
        }
        return null;
    }

    private LayoutElement createInput(DialogParts.Input input) {
        DialogParts.InputControl control = input.control();
        if (control instanceof DialogParts.BooleanInput b) {
            Checkbox box = Checkbox.builder(b.label(), font).selected(b.initial()).build();
            valueGetters.put(input.key(), new DialogActions.ValueGetter() {
                public String asTemplateSubstitution() {
                    return box.selected() ? b.onTrue() : b.onFalse();
                }

                public Tag asTag() {
                    return ByteTag.valueOf(box.selected());
                }
            });
            return box;
        }
        if (control instanceof DialogParts.NumberRangeInput n) {
            Slider slider = new Slider(n, n.rangeInfo().initialSliderValue());
            valueGetters.put(input.key(), new DialogActions.ValueGetter() {
                public String asTemplateSubstitution() {
                    return slider.stringValueToSend();
                }

                public Tag asTag() {
                    return FloatTag.valueOf(slider.floatValueToSend());
                }
            });
            return slider;
        }
        if (control instanceof DialogParts.SingleOptionInput s) {
            DialogParts.SingleOptionInput.Entry initial = s.initial().orElse(s.entries().getFirst());
            CycleButton.Builder<DialogParts.SingleOptionInput.Entry> builder = CycleButton
                .builder(DialogParts.SingleOptionInput.Entry::displayOrDefault).withValues(s.entries()).withInitialValue(initial);
            if (!s.labelVisible()) {
                builder.displayOnlyValue();
            }
            CycleButton<DialogParts.SingleOptionInput.Entry> button = builder.create(0, 0, s.width(), 20, s.label());
            valueGetters.put(input.key(), DialogActions.ValueGetter.of(() -> button.getValue().id()));
            return button;
        }
        DialogParts.TextInput t = (DialogParts.TextInput) control;
        LayoutElement element;
        Supplier<String> getter;
        if (t.multiline().isPresent()) {
            DialogParts.TextInput.MultilineOptions multiline = t.multiline().get();
            int height = multiline.height().orElseGet(() -> Math.min(9 * multiline.maxLines().orElse(4) + 8, 512));
            MultiLineEditBox box = new MultiLineEditBox(font, 0, 0, t.width(), height, CommonComponents.EMPTY, t.label());
            box.setCharacterLimit(t.maxLength());
            box.setValue(t.initial());
            element = box;
            getter = box::getValue;
        } else {
            EditBox box = new EditBox(font, t.width(), 20, t.label());
            box.setMaxLength(t.maxLength());
            box.setValue(t.initial());
            element = box;
            getter = box::getValue;
        }
        LayoutElement wrapped = t.labelVisible() ? CommonLayouts.labeledElement(font, element, t.label()) : element;
        valueGetters.put(input.key(), new DialogActions.ValueGetter() {
            public String asTemplateSubstitution() {
                return escapeWithoutQuotes(getter.get());
            }

            public Tag asTag() {
                return StringTag.valueOf(getter.get());
            }
        });
        return wrapped;
    }

    /** Native {@code StringTag.escapeWithoutQuotes}. */
    static String escapeWithoutQuotes(String input) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '"', '\'', '\\' -> result.append('\\').append(c);
                case '\b' -> result.append("\\b");
                case '\t' -> result.append("\\t");
                case '\n' -> result.append("\\n");
                case '\f' -> result.append("\\f");
                case '\r' -> result.append("\\r");
                default -> {
                    if (c < ' ') {
                        result.append("\\x").append(String.format("%02x", (int) c));
                    } else {
                        result.append(c);
                    }
                }
            }
        }
        return result.toString();
    }

    @Override
    public boolean isPauseScreen() {
        return dialog.common().pause();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return dialog.common().canCloseWithEscape();
    }

    @Override
    public void onClose() {
        runAction(onClose.get(), Dialog.DialogAction.CLOSE);
    }

    public void runAction(Optional<DialogClick> action) {
        runAction(action, dialog.common().afterAction());
    }

    /** Native DialogBodyHandlers.runActionOnParent: a clicked text part's click event runs through the dialog. */
    private void runStyleClick(net.minecraft.network.chat.Style style) {
        DialogTextClicks.toDialogClick(style.getClickEvent(), minecraft).ifPresent(click -> runAction(Optional.of(click)));
    }

    public void runAction(Optional<DialogClick> action, Dialog.DialogAction afterAction) {
        Screen screenToActivate = switch (afterAction) {
            case NONE -> this;
            case CLOSE -> previousScreen;
            case WAIT_FOR_RESPONSE -> new WaitingForResponseScreen(previousScreen);
        };
        if (action.isPresent()) {
            handleClick(action.get(), screenToActivate);
        } else {
            minecraft.setScreen(screenToActivate);
        }
    }

    private void handleClick(DialogClick event, @Nullable Screen activeScreen) {
        Minecraft mc = minecraft;
        switch (event) {
            case DialogClick.RunCommand run -> {
                String command = run.command().startsWith("/") ? run.command().substring(1) : run.command();
                if (mc.getConnection() != null && !mc.getConnection().sendUnsignedCommand(command)) {
                    mc.getConnection().sendCommand(command);
                }
                mc.setScreen(activeScreen);
            }
            case DialogClick.ShowDialog show -> ClientDialogs.show(show.dialog().value(), activeScreen);
            case DialogClick.Custom custom -> {
                if (mc.getConnection() != null && mc.getConnection().hasChannel(DialogNetwork.CustomClickAction.TYPE)) {
                    PacketDistributor.sendToServer(new DialogNetwork.CustomClickAction(custom.id(), custom.payload()));
                }
                mc.setScreen(activeScreen);
            }
            case DialogClick.OpenUrl url -> {
                if (mc.options.chatLinks().get()) {
                    if (mc.options.chatLinksPrompt().get()) {
                        mc.setScreen(new ConfirmLinkScreen(result -> {
                            if (result) {
                                Util.getPlatform().openUri(url.uri());
                            }
                            mc.setScreen(activeScreen);
                        }, url.uri().toString(), false));
                    } else {
                        Util.getPlatform().openUri(url.uri());
                    }
                }
            }
            case DialogClick.OpenFile file -> {
                Util.getPlatform().openFile(new java.io.File(file.path()));
                activate(activeScreen);
            }
            case DialogClick.SuggestCommand suggest -> {
                if (activeScreen != null) {
                    ((com.coolfreeze23.vbparity.systems.command.mixin.ScreenInvoker) activeScreen).vbp$insertText(suggest.command(), true);
                }
                activate(activeScreen);
            }
            case DialogClick.CopyToClipboard copy -> {
                mc.keyboardHandler.setClipboard(copy.value());
                activate(activeScreen);
            }
            case DialogClick.ChangePage page -> activate(activeScreen);
        }
    }

    private void activate(@Nullable Screen activeScreen) {
        if (minecraft.screen != activeScreen) {
            minecraft.setScreen(activeScreen);
        }
    }

    /** Native {@code ItemDisplayWidget}: the item, its decorations and its tooltip. */
    private static final class ItemWidget extends AbstractWidget {
        private final ItemStack stack;
        private final boolean decorations;
        private final boolean tooltip;

        /** Native: without a description the widget's message (narration) is the item's name. */
        ItemWidget(DialogParts.ItemBody item) {
            this(item, item.item().getHoverName());
        }

        ItemWidget(DialogParts.ItemBody item, Component message) {
            super(0, 0, item.width(), item.height(), message);
            this.stack = item.item();
            this.decorations = item.showDecorations();
            this.tooltip = item.showTooltip();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.pose().pushPose();
            graphics.pose().translate(getX(), getY(), 0.0F);
            graphics.pose().scale(getWidth() / 16.0F, getHeight() / 16.0F, 1.0F);
            graphics.renderItem(stack, 0, 0);
            if (decorations) {
                graphics.renderItemDecorations(Minecraft.getInstance().font, stack, 0, 0);
            }
            graphics.pose().popPose();
            if (tooltip && isHovered()) {
                graphics.renderTooltip(Minecraft.getInstance().font, stack, mouseX, mouseY);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }

        @Override
        public boolean isActive() {
            return false;
        }
    }

    private static final class Slider extends AbstractSliderButton {
        private final DialogParts.NumberRangeInput input;

        Slider(DialogParts.NumberRangeInput input, double initial) {
            super(0, 0, input.width(), 20, computeMessage(input, initial), initial);
            this.input = input;
        }

        @Override
        protected void updateMessage() {
            setMessage(computeMessage(input, value));
        }

        @Override
        protected void applyValue() {
        }

        String stringValueToSend() {
            return valueToString(floatValueToSend());
        }

        float floatValueToSend() {
            return input.rangeInfo().computeScaledValue((float) value);
        }

        private static Component computeMessage(DialogParts.NumberRangeInput input, double sliderValue) {
            return input.computeLabel(valueToString(input.rangeInfo().computeScaledValue((float) sliderValue)));
        }

        private static String valueToString(float v) {
            int intV = (int) v;
            return intV == v ? Integer.toString(intV) : Float.toString(v);
        }
    }

    /** Native {@code WaitingForResponseScreen}. */
    public static final class WaitingForResponseScreen extends Screen {
        private static final Component TITLE = Component.translatable("gui.waitingForResponse.title");
        private static final Component[] BUTTON_LABELS = new Component[]{
            Component.empty(),
            Component.translatable("gui.waitingForResponse.button.inactive", 4),
            Component.translatable("gui.waitingForResponse.button.inactive", 3),
            Component.translatable("gui.waitingForResponse.button.inactive", 2),
            Component.translatable("gui.waitingForResponse.button.inactive", 1),
            CommonComponents.GUI_BACK
        };
        @Nullable
        private final Screen previousScreen;
        private final HeaderAndFooterLayout layout;
        private final Button closeButton;
        private int ticks;

        public WaitingForResponseScreen(@Nullable Screen nextScreen) {
            super(TITLE);
            this.previousScreen = nextScreen;
            this.layout = new HeaderAndFooterLayout(this, 33, 0);
            this.closeButton = Button.builder(CommonComponents.GUI_BACK, b -> onClose()).width(200).build();
        }

        @Nullable
        public Screen previousScreen() {
            return previousScreen;
        }

        @Override
        protected void init() {
            super.init();
            layout.addTitleHeader(TITLE, font);
            layout.addToContents(closeButton);
            closeButton.visible = false;
            closeButton.active = false;
            layout.visitWidgets(this::addRenderableWidget);
            repositionElements();
        }

        @Override
        protected void repositionElements() {
            layout.arrangeElements();
            FrameLayout.centerInRectangle(layout, getRectangle());
        }

        @Override
        public void tick() {
            super.tick();
            if (!closeButton.active) {
                int secondsVisible = ticks++ / 20;
                closeButton.visible = secondsVisible >= 1;
                closeButton.setMessage(BUTTON_LABELS[Math.min(secondsVisible, 5)]);
                if (secondsVisible == 5) {
                    closeButton.active = true;
                    triggerImmediateNarration(true);
                }
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public boolean shouldCloseOnEsc() {
            return closeButton.active;
        }

        @Override
        public void onClose() {
            minecraft.setScreen(previousScreen);
        }
    }

}
