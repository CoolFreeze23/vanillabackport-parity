package com.coolfreeze23.vbparity.vui.debug;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * Native 26.2 DebugOptionsScreen (F3+F6): a searchable list of every debug entry, grouped by category, each with
 * Off / In Overlay / Always buttons, and the Default / Performance profile buttons. The debug overlay is drawn behind
 * the screen's blur like native.
 */
public class DebugOptionsScreen extends Screen {
    private static final Component TITLE = Component.translatable("debug.options.title");
    private static final Component SUBTITLE = Component.translatable("debug.options.warning").withColor(-2142128);
    private static final Component ENABLED_TEXT = Component.translatable("debug.entry.always");
    private static final Component IN_OVERLAY_TEXT = Component.translatable("debug.entry.overlay");
    private static final Component DISABLED_TEXT = CommonComponents.OPTION_OFF;
    private static final Component NOT_ALLOWED_TOOLTIP = Component.translatable("debug.options.notAllowed.tooltip");
    private static final Style SEARCH_HINT_STYLE = Style.EMPTY.withColor(ChatFormatting.GRAY).withItalic(true);
    private static final Component SEARCH = Component.translatable("debug.options.search").withStyle(SEARCH_HINT_STYLE);
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this, 61, 33);
    private OptionList optionList;
    private EditBox searchBox;
    private final List<Button> profileButtons = new ArrayList<>();

    public DebugOptionsScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        this.profileButtons.clear();
        LinearLayout header = this.layout.addToHeader(LinearLayout.vertical().spacing(8));
        this.optionList = new OptionList();
        int width = this.optionList.getRowWidth();
        LinearLayout title = LinearLayout.horizontal().spacing(8);
        title.addChild(new SpacerElement(width / 3, 1));
        title.addChild(new StringWidget(TITLE, this.font), title.newCellSettings().alignVerticallyMiddle());
        this.searchBox = new EditBox(this.font, 0, 0, width / 3, 20, this.searchBox, SEARCH);
        this.searchBox.setResponder(value -> this.optionList.updateSearch(value));
        this.searchBox.setHint(SEARCH);
        title.addChild(this.searchBox);
        header.addChild(title, LayoutSettings::alignHorizontallyCenter);
        header.addChild(new MultiLineTextWidget(SUBTITLE, this.font).setMaxWidth(width).setCentered(true), LayoutSettings::alignHorizontallyCenter);
        this.layout.addToContents(this.optionList);
        LinearLayout bottom = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
        this.addProfileButton(DebugProfile.DEFAULT, bottom);
        this.addProfileButton(DebugProfile.PERFORMANCE, bottom);
        bottom.addChild(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).width(60).build());
        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
        if (!this.searchBox.getValue().isEmpty()) {
            this.optionList.updateSearch(this.searchBox.getValue());
        }
    }

    @Override
    protected void setInitialFocus() {
        this.setInitialFocus(this.searchBox);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.minecraft.level != null) {
            NativeDebugOverlay.render(this.minecraft.getDebugOverlay(), graphics);
        }
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
    }

    private void addProfileButton(DebugProfile profile, LinearLayout bottom) {
        Button button = Button.builder(profile.displayName(), b -> {
            DebugEntryList entries = DebugEntryList.get();
            entries.loadProfile(profile);
            entries.save();
            this.optionList.refreshEntries();
            for (Button other : this.profileButtons) {
                other.active = true;
            }
            b.active = false;
        }).width(120).build();
        button.active = !DebugEntryList.get().isUsingProfile(profile);
        this.profileButtons.add(button);
        bottom.addChild(button);
    }

    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();
        if (this.optionList != null) {
            this.optionList.updateSize(this.width, this.layout);
        }
    }

    /** Native: the Debug Options key combination closes the screen again. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int modifier = DebugKeys.keyCode(DebugKeys.MODIFIER);
        if (DebugKeys.matches(DebugKeys.DEBUG_OPTIONS, keyCode) && modifier != -1
            && com.mojang.blaze3d.platform.InputConstants.isKeyDown(this.minecraft.getWindow().getWindow(), modifier)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Refreshes the rows after a debug key changed an entry while the screen is open (native KeyboardHandler). */
    public void refresh() {
        if (this.optionList != null) {
            this.optionList.refreshEntries();
        }
    }

    abstract static class AbstractOptionEntry extends ContainerObjectSelectionList.Entry<AbstractOptionEntry> {
        abstract void refreshEntry();
    }

    private final class CategoryEntry extends AbstractOptionEntry {
        private final Component category;

        CategoryEntry(Component category) {
            this.category = category;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovering,
                           float partialTick) {
            graphics.drawCenteredString(DebugOptionsScreen.this.minecraft.font, this.category, left + width / 2, top + 5, -1);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return ImmutableList.of();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return ImmutableList.of(new NarratableEntry() {
                @Override
                public NarratableEntry.NarrationPriority narrationPriority() {
                    return NarratableEntry.NarrationPriority.HOVERED;
                }

                @Override
                public void updateNarration(NarrationElementOutput output) {
                    output.add(NarratedElementType.TITLE, CategoryEntry.this.category);
                }
            });
        }

        @Override
        void refreshEntry() {
        }
    }

    private final class OptionEntry extends AbstractOptionEntry {
        private final ResourceLocation location;
        private final List<AbstractWidget> children = new ArrayList<>();
        private final CycleButton<Boolean> always;
        private final CycleButton<Boolean> overlay;
        private final CycleButton<Boolean> never;
        private final String name;
        private final boolean isAllowed;

        OptionEntry(ResourceLocation location) {
            this.location = location;
            NativeDebugEntries.Entry entry = NativeDebugEntries.get(location);
            this.isAllowed = entry != null && entry.isAllowed(DebugOptionsScreen.this.minecraft.showOnlyReducedInfo());
            String path = location.getPath();
            this.name = this.isAllowed ? path : ChatFormatting.ITALIC + path;
            this.always = CycleButton.booleanBuilder(ENABLED_TEXT.copy().withColor(-2142128), ENABLED_TEXT.copy().withColor(-4539718))
                .withInitialValue(false)
                .displayOnlyValue()
                .withCustomNarration(this::narrateButton)
                .create(10, 5, 60, 16, Component.literal(path), (b, v) -> this.setValue(DebugEntryStatus.ALWAYS_ON));
            this.overlay = CycleButton.booleanBuilder(IN_OVERLAY_TEXT.copy().withColor(-171), IN_OVERLAY_TEXT.copy().withColor(-4539718))
                .withInitialValue(false)
                .displayOnlyValue()
                .withCustomNarration(this::narrateButton)
                .create(10, 5, 60, 16, Component.literal(path), (b, v) -> this.setValue(DebugEntryStatus.IN_OVERLAY));
            this.never = CycleButton.booleanBuilder(DISABLED_TEXT.copy().withColor(-1), DISABLED_TEXT.copy().withColor(-4539718))
                .withInitialValue(false)
                .displayOnlyValue()
                .withCustomNarration(this::narrateButton)
                .create(10, 5, 60, 16, Component.literal(path), (b, v) -> this.setValue(DebugEntryStatus.NEVER));
            this.children.add(this.never);
            this.children.add(this.overlay);
            this.children.add(this.always);
            this.refreshEntry();
        }

        private MutableComponent narrateButton(CycleButton<Boolean> button) {
            DebugEntryStatus status = DebugEntryList.get().getStatus(this.location);
            MutableComponent current = Component.translatable("debug.entry.currently." + status.getSerializedName(), this.name);
            return CommonComponents.optionNameValue(current, button.getMessage());
        }

        private void setValue(DebugEntryStatus status) {
            DebugEntryList.get().setStatus(this.location, status);
            for (Button button : DebugOptionsScreen.this.profileButtons) {
                button.active = true;
            }
            this.refreshEntry();
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return this.children;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return this.children;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovering,
                           float partialTick) {
            graphics.drawString(DebugOptionsScreen.this.minecraft.font, this.name, left, top + 5, this.isAllowed ? -1 : -8355712);
            int buttonsStartX = left + width - this.never.getWidth() - this.overlay.getWidth() - this.always.getWidth();
            if (!this.isAllowed && hovering && mouseX < buttonsStartX) {
                DebugOptionsScreen.this.setTooltipForNextRenderPass(NOT_ALLOWED_TOOLTIP);
            }
            this.never.setX(buttonsStartX);
            this.overlay.setX(this.never.getX() + this.never.getWidth());
            this.always.setX(this.overlay.getX() + this.overlay.getWidth());
            this.always.setY(top);
            this.overlay.setY(top);
            this.never.setY(top);
            this.always.render(graphics, mouseX, mouseY, partialTick);
            this.overlay.render(graphics, mouseX, mouseY, partialTick);
            this.never.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        void refreshEntry() {
            DebugEntryStatus status = DebugEntryList.get().getStatus(this.location);
            this.always.setValue(status == DebugEntryStatus.ALWAYS_ON);
            this.overlay.setValue(status == DebugEntryStatus.IN_OVERLAY);
            this.never.setValue(status == DebugEntryStatus.NEVER);
            this.always.active = !this.always.getValue();
            this.overlay.active = !this.overlay.getValue();
            this.never.active = !this.never.getValue();
        }
    }

    final class OptionList extends ContainerObjectSelectionList<AbstractOptionEntry> {
        private static final Comparator<Map.Entry<ResourceLocation, NativeDebugEntries.Entry>> COMPARATOR = (a, b) -> {
            int byCategory = Float.compare(a.getValue().category().sortKey, b.getValue().category().sortKey);
            if (byCategory != 0) {
                return byCategory;
            }
            int byPath = a.getKey().getPath().compareTo(b.getKey().getPath());
            return byPath != 0 ? byPath : a.getKey().getNamespace().compareTo(b.getKey().getNamespace());
        };

        OptionList() {
            super(Minecraft.getInstance(), DebugOptionsScreen.this.width, DebugOptionsScreen.this.layout.getContentHeight(),
                DebugOptionsScreen.this.layout.getHeaderHeight(), 20);
            this.updateSearch("");
        }

        @Override
        public int getRowWidth() {
            return 350;
        }

        void refreshEntries() {
            this.children().forEach(AbstractOptionEntry::refreshEntry);
        }

        void updateSearch(String value) {
            this.clearEntries();
            List<Map.Entry<ResourceLocation, NativeDebugEntries.Entry>> all = new ArrayList<>(NativeDebugEntries.allEntries().entrySet());
            all.sort(COMPARATOR);
            NativeDebugEntries.Category current = null;
            for (Map.Entry<ResourceLocation, NativeDebugEntries.Entry> entry : all) {
                if (entry.getKey().getPath().contains(value)) {
                    NativeDebugEntries.Category category = entry.getValue().category();
                    if (category != current) {
                        this.addEntry(new CategoryEntry(category.label));
                        current = category;
                    }
                    this.addEntry(new OptionEntry(entry.getKey()));
                }
            }
            this.setScrollAmount(this.getScrollAmount());
        }
    }
}
