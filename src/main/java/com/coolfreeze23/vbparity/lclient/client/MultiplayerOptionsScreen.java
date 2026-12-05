package com.coolfreeze23.vbparity.lclient.client;

import com.coolfreeze23.vbparity.lclient.lan.LanServer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 MultiplayerOptionsScreen ("Open to LAN" in the pause menu): a LAN on/off switch (a published world can be
 * closed again), the port, and the game mode and command permission for other players, all applied with
 * "Apply Changes". Native's "Online" scope and the presence update need 26.x's Xbox social service and are left out,
 * as native itself only offers LAN here without it.
 */
public class MultiplayerOptionsScreen extends Screen {
    private static final int PORT_LOWER_BOUND = 1024;
    private static final int PORT_HIGHER_BOUND = 65535;
    private static final Component TITLE = Component.translatable("options.multiplayer.title");
    private static final Component ALLOW_COMMANDS_LABEL = Component.translatable("selectWorld.allowCommands");
    private static final Component GAME_MODE_LABEL = Component.translatable("selectWorld.gameMode");
    private static final Component PORT_INFO_TEXT = Component.translatable("lanServer.port");
    private static final Component PORT_UNAVAILABLE = Component.translatable("lanServer.port.unavailable", PORT_LOWER_BOUND, PORT_HIGHER_BOUND);
    private static final Component INVALID_PORT = Component.translatable("lanServer.port.invalid", PORT_LOWER_BOUND, PORT_HIGHER_BOUND);
    private static final Component OTHER_PLAYERS_HEADER = Component.translatable("menu.multiplayerOptions.otherPlayers.header")
        .withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD);
    private static final Component APPLY_CHANGES = Component.translatable("menu.multiplayerOptions.applyChanges");
    private static final Component LAN_TOOLTIP = Component.translatable("menu.multiplayerOptions.network.lan.tooltip");
    private static final Component OFF_TOOLTIP = Component.translatable("menu.multiplayerOptions.network.off.tooltip");
    private static final Component GAME_MODE_DISABLED_HARDCORE = Component.translatable("options.worldOptions.game_mode.disabled.tooltip");
    private static final Component ALLOW_COMMANDS_DISABLED = Component.translatable("options.worldOptions.allow_commands.disabled.tooltip");
    private static final ResourceLocation INWORLD_MENU_LIST_BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/inworld_menu_list_background.png");

    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private final Screen lastScreen;
    private boolean wantedLan;
    private GameType gameMode = GameType.SURVIVAL;
    private boolean commands;
    private int port = HttpUtil.getAvailablePort();
    private boolean portValid = true;
    @Nullable
    private Button applyChanges;
    @Nullable
    private EditBox portEdit;
    @Nullable
    private StringWidget portLabel;
    private boolean initialLan;
    private GameType initialGameMode = GameType.SURVIVAL;
    private boolean initialCommands;
    private int initialPort;

    public MultiplayerOptionsScreen(Screen lastScreen) {
        super(TITLE);
        this.lastScreen = lastScreen;
    }

    @Override
    protected void init() {
        IntegratedServer server = this.minecraft.getSingleplayerServer();
        if (server == null) {
            this.onClose();
            return;
        }
        LanServer lan = (LanServer) server;
        this.layout.addTitleHeader(this.title, this.font);
        LinearLayout content = this.layout.addToContents(LinearLayout.vertical().spacing(8));
        content.defaultCellSetting().alignHorizontallyCenter();
        this.initialLan = server.isPublished();
        content.addChild(CycleButton.onOffBuilder(this.initialLan)
            .withTooltip(on -> Tooltip.create(on ? LAN_TOOLTIP : OFF_TOOLTIP))
            .create(Component.translatable("menu.multiplayerOptions.lan"), (button, value) -> {
                this.wantedLan = value;
                this.updatePortControlsState();
                this.updateApplyChangesActiveState();
            }));
        this.wantedLan = this.initialLan;
        if (this.initialLan) {
            this.port = server.getPort();
            this.initialPort = this.port;
        }

        this.applyChanges = Button.builder(APPLY_CHANGES, b -> {
            this.minecraft.setScreen(null);
            if (this.gameMode != this.initialGameMode) {
                lan.vbp$setGameTypeForOtherPlayers(this.gameMode);
            }
            if (this.commands != this.initialCommands) {
                lan.vbp$setCommandsAllowedForOtherPlayers(this.commands);
            }
            if (this.wantedLan != this.initialLan || this.lanPortChanged()) {
                this.changeMultiplayerScope(lan);
            }
        }).build();
        this.applyChanges.active = false;
        this.portEdit = new EditBox(this.font, 150, 20, PORT_INFO_TEXT);
        this.portEdit.setResponder(value -> {
            this.setPortError(this.tryParsePort(value));
            this.portEdit.setHint(Component.literal(String.valueOf(this.port)));
            this.updateApplyChangesActiveState();
        });
        if (this.initialLan) {
            this.portEdit.setValue(String.valueOf(this.port));
        }

        LinearLayout portRow = LinearLayout.vertical().spacing(4);
        this.portLabel = portRow.addChild(new StringWidget(PORT_INFO_TEXT, this.font));
        portRow.addChild(this.portEdit);
        content.addChild(portRow);
        content.addChild(new StringWidget(OTHER_PLAYERS_HEADER, this.font));
        LinearLayout otherPlayers = content.addChild(LinearLayout.horizontal().spacing(8));
        otherPlayers.defaultCellSetting().alignHorizontallyCenter();
        this.gameMode = lan.vbp$gameTypeForOtherPlayers();
        this.initialGameMode = this.gameMode;
        CycleButton<GameType> gameModeButton = otherPlayers.addChild(CycleButton.builder(GameType::getShortDisplayName)
            .withValues(GameType.SURVIVAL, GameType.SPECTATOR, GameType.CREATIVE, GameType.ADVENTURE)
            .withInitialValue(this.gameMode)
            .create(0, 0, 150, 20, GAME_MODE_LABEL, (button, value) -> {
                this.gameMode = value;
                this.updateApplyChangesActiveState();
            }));
        this.commands = lan.vbp$commandsAllowedForOtherPlayers();
        this.initialCommands = this.commands;
        CycleButton<Boolean> allowCommandsButton = otherPlayers.addChild(CycleButton.onOffBuilder(this.commands)
            .create(0, 0, 150, 20, ALLOW_COMMANDS_LABEL, (button, value) -> {
                this.commands = value;
                this.updateApplyChangesActiveState();
            }));
        if (server.isHardcore()) {
            gameModeButton.active = false;
            gameModeButton.setTooltip(Tooltip.create(GAME_MODE_DISABLED_HARDCORE));
            allowCommandsButton.active = false;
            allowCommandsButton.setTooltip(Tooltip.create(ALLOW_COMMANDS_DISABLED));
        }

        LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(this.applyChanges);
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose()).build());
        this.layout.visitWidgets(this::addRenderableWidget);
        this.updatePortControlsState();
        this.repositionElements();
    }

    private void updatePortControlsState() {
        if (this.portEdit != null) {
            String desired = this.wantedLan && this.initialLan ? String.valueOf(this.initialPort) : "";
            if (!this.portEdit.getValue().equals(desired)) {
                this.portEdit.setValue(desired);
            }
            this.portEdit.setEditable(this.wantedLan);
            this.portEdit.active = this.wantedLan;
            this.portEdit.setHint(this.wantedLan ? Component.literal(String.valueOf(this.port)) : Component.empty());
            if (!this.wantedLan) {
                this.portEdit.setFocused(false);
                this.setPortError(null);
            }
        }
        if (this.portLabel != null) {
            this.portLabel.setMessage(this.wantedLan ? PORT_INFO_TEXT : PORT_INFO_TEXT.copy().withStyle(ChatFormatting.GRAY));
        }
    }

    private void setPortError(@Nullable Component errorMessage) {
        if (this.portEdit != null) {
            this.portValid = errorMessage == null;
            if (errorMessage == null) {
                this.portEdit.setTextColor(-2039584);
                this.portEdit.setTooltip(null);
            } else {
                this.portEdit.setTextColor(-2142128);
                this.portEdit.setTooltip(Tooltip.create(errorMessage));
            }
        }
    }

    private void changeMultiplayerScope(LanServer lan) {
        if (lan.vbp$unpublish()) {
            this.sendPublishMessage(Component.translatable("menu.multiplayerOptions.publish.stopped"));
        }
        if (this.wantedLan) {
            if (!lan.vbp$publish(this.port)) {
                this.sendPublishMessage(Component.translatable("commands.publish.failed"));
            } else {
                this.sendPublishMessage(Component.translatable("menu.multiplayerOptions.publish.started.lan",
                    ComponentUtils.copyOnClickText(String.valueOf(this.port))));
            }
        }
    }

    private void updateApplyChangesActiveState() {
        if (this.applyChanges != null) {
            this.applyChanges.active = (!this.wantedLan || this.portValid) && this.hasSettingsChanges();
        }
    }

    private boolean lanPortChanged() {
        return this.wantedLan && this.initialLan && this.port != this.initialPort;
    }

    private boolean hasSettingsChanges() {
        return this.wantedLan != this.initialLan || this.gameMode != this.initialGameMode || this.commands != this.initialCommands || this.lanPortChanged();
    }

    private void sendPublishMessage(Component message) {
        this.minecraft.gui.getChat().addMessage(message);
        this.minecraft.getNarrator().say(message);
        this.minecraft.updateTitle();
    }

    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.lastScreen);
    }

    @Nullable
    private Component tryParsePort(String value) {
        if (value.isBlank()) {
            this.port = HttpUtil.getAvailablePort();
            return null;
        }
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < PORT_LOWER_BOUND || parsed > PORT_HIGHER_BOUND) {
                return INVALID_PORT;
            } else if (parsed != this.initialPort && !HttpUtil.isPortAvailable(parsed)) {
                return PORT_UNAVAILABLE;
            }
            this.port = parsed;
            return null;
        } catch (NumberFormatException e) {
            this.port = HttpUtil.getAvailablePort();
            return INVALID_PORT;
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        ResourceLocation headerSeparator = this.minecraft.level == null ? Screen.HEADER_SEPARATOR : Screen.INWORLD_HEADER_SEPARATOR;
        ResourceLocation footerSeparator = this.minecraft.level == null ? Screen.FOOTER_SEPARATOR : Screen.INWORLD_FOOTER_SEPARATOR;
        RenderSystem.enableBlend();
        graphics.blit(headerSeparator, 0, this.layout.getHeaderHeight() - 2, 0.0F, 0.0F, this.width, 2, 32, 2);
        graphics.blit(footerSeparator, 0, this.height - this.layout.getFooterHeight() - 2, 0.0F, 0.0F, this.width, 2, 32, 2);
        graphics.blit(INWORLD_MENU_LIST_BACKGROUND, 0, this.layout.getHeaderHeight(), (float) this.width,
            (float) (this.height - this.layout.getFooterHeight()), this.width, this.layout.getContentHeight() - 2, 32, 32);
        RenderSystem.disableBlend();
    }
}
