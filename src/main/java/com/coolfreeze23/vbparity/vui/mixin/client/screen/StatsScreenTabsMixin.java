package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.MenuTabBar;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.LoadingDotsText;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 StatsScreen: a tab bar at the top (General / Items / Mobs, native MenuTabBar) instead of the 1.21.1
 * title and the three buttons above Done; while the stats download, every tab shows "Downloading statistics..." with
 * loading dots and only General is active; afterwards Items and Mobs are inactive with "gui.stats.none_found" when
 * they would be empty. The tab header has the tab-header background and the footer its separator.
 */
@Mixin(StatsScreen.class)
public abstract class StatsScreenTabsMixin extends Screen {
    @Shadow
    @Final
    private static Component PENDING_TEXT;
    @Shadow
    @Final
    private static Component GENERAL_BUTTON;
    @Shadow
    @Final
    private static Component ITEMS_BUTTON;
    @Shadow
    @Final
    private static Component MOBS_BUTTON;
    @Shadow
    private HeaderAndFooterLayout layout;
    @Shadow
    @Nullable
    private ObjectSelectionList<?> activeList;
    @Shadow
    private boolean isLoading;

    @Shadow
    public abstract void initLists();

    @Shadow
    public abstract void setActiveList(@Nullable ObjectSelectionList<?> activeList);

    @Unique
    @Nullable
    private MenuTabBar vbp$tabs;

    protected StatsScreenTabsMixin(Component title) {
        super(title);
    }

    @Unique
    private static java.lang.reflect.Field[] vbp$listFields;

    /** The three 1.21.1 lists (their classes are package-private, so they are read reflectively). */
    @Unique
    private List<ObjectSelectionList<?>> vbp$lists() {
        try {
            if (vbp$listFields == null) {
                java.lang.reflect.Field[] fields = new java.lang.reflect.Field[3];
                String[] names = {"statsList", "itemStatsList", "mobsStatsList"};
                for (int i = 0; i < 3; i++) {
                    fields[i] = StatsScreen.class.getDeclaredField(names[i]);
                    fields[i].setAccessible(true);
                }
                vbp$listFields = fields;
            }
            java.util.List<ObjectSelectionList<?>> lists = new java.util.ArrayList<>(3);
            for (java.lang.reflect.Field field : vbp$listFields) {
                lists.add((ObjectSelectionList<?>) field.get(this));
            }
            return lists;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Unique
    private void vbp$buildTabs() {
        if (this.vbp$tabs != null) {
            this.removeWidget(this.vbp$tabs);
        }
        this.vbp$tabs = new MenuTabBar(List.of(GENERAL_BUTTON, ITEMS_BUTTON, MOBS_BUTTON), index -> {
            if (!this.isLoading) {
                this.setActiveList(this.vbp$lists().get(index));
            }
        });
        this.addRenderableWidget(this.vbp$tabs);
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void vbp$init(CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        ci.cancel();
        this.layout = new HeaderAndFooterLayout(this);
        this.vbp$buildTabs();
        this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).width(200).build());
        this.layout.visitWidgets(this::addRenderableWidget);
        if (this.isLoading) {
            this.vbp$tabs.setTabActiveState(0, true);
            this.vbp$tabs.setTabActiveState(1, false);
            this.vbp$tabs.setTabActiveState(2, false);
            this.vbp$tabs.selectTab(0, false);
            this.minecraft.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
        } else {
            // A resize rebuilds the screen: keep the lists and the selected tab.
            int selected = Math.max(0, this.vbp$lists().indexOf(this.activeList));
            ObjectSelectionList<?> list = this.activeList;
            this.activeList = null;
            this.vbp$tabStates();
            this.vbp$tabs.selectTab(selected, false);
            if (this.activeList == null && list != null) {
                this.setActiveList(list);
            }
        }
        this.repositionElements();
    }

    @Unique
    private void vbp$tabStates() {
        List<ObjectSelectionList<?>> lists = this.vbp$lists();
        for (int i = 1; i < 3; i++) {
            boolean active = lists.get(i) != null && !lists.get(i).children().isEmpty();
            this.vbp$tabs.setTabActiveState(i, active);
            this.vbp$tabs.setTabTooltip(i, active ? null : Tooltip.create(Component.translatable("gui.stats.none_found")));
        }
    }

    @Inject(method = "onStatsUpdated", at = @At("HEAD"), cancellable = true)
    private void vbp$statsUpdated(CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        ci.cancel();
        if (this.isLoading) {
            this.initLists();
            this.isLoading = false;
            this.vbp$buildTabs();
            this.setFocused(this.vbp$tabs);
            this.vbp$tabs.setTabActiveState(0, true);
            this.vbp$tabStates();
            this.vbp$tabs.selectTab(0, false);
            this.repositionElements();
        }
    }

    @Inject(method = "repositionElements", at = @At("HEAD"), cancellable = true)
    private void vbp$reposition(CallbackInfo ci) {
        if (!NativeScreens.on() || this.vbp$tabs == null) {
            return;
        }
        ci.cancel();
        this.vbp$tabs.arrangeElements(this.width);
        this.layout.setHeaderHeight(this.vbp$tabs.bottom());
        this.layout.arrangeElements();
        if (this.activeList != null) {
            this.activeList.updateSize(this.width, this.layout);
        }
    }

    /** Native: the statistics screen pauses like any menu, also while loading. */
    @Inject(method = "isPauseScreen", at = @At("HEAD"), cancellable = true)
    private void vbp$pause(CallbackInfoReturnable<Boolean> cir) {
        if (NativeScreens.on()) {
            cir.setReturnValue(true);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return NativeScreens.on() && this.vbp$tabs != null && this.vbp$tabs.keyPressed(keyCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (NativeScreens.on() && this.vbp$tabs != null) {
            if (this.isLoading) {
                // Native LoadingTab: the dots in the middle of the tab area, 30 px above centre.
                int top = this.layout.getHeaderHeight();
                int centerY = top + (this.height - this.layout.getFooterHeight() - top) / 2 - 15;
                int boxHeight = 2 + 9 + 6 + 9 + 2;
                int y = centerY - boxHeight / 2;
                graphics.drawCenteredString(this.font, PENDING_TEXT, this.width / 2, y + 2, -1);
                graphics.drawCenteredString(this.font, LoadingDotsText.get(net.minecraft.Util.getMillis()), this.width / 2, y + boxHeight - 9 - 2, -8355712);
            }
            RenderSystem.enableBlend();
            graphics.blit(Screen.FOOTER_SEPARATOR, 0, this.height - this.layout.getFooterHeight(), 0.0F, 0.0F, this.width, 2, 32, 2);
            RenderSystem.disableBlend();
        }
    }

    @Override
    protected void renderMenuBackground(GuiGraphics graphics) {
        if (NativeScreens.on() && this.vbp$tabs != null) {
            graphics.blit(CreateWorldScreen.TAB_HEADER_BACKGROUND, 0, 0, 0.0F, 0.0F, this.width, this.layout.getHeaderHeight(), 16, 16);
            this.renderMenuBackground(graphics, 0, this.layout.getHeaderHeight(), this.width, this.height);
        } else {
            super.renderMenuBackground(graphics);
        }
    }
}
