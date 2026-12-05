package com.coolfreeze23.vbparity.vui.screen.world;

import com.coolfreeze23.vbparity.vui.menu.NativeGameRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.LockIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.EqualSpacingLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ServerboundLockDifficultyPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 WorldOptionsScreen (Options → "World Options..." while in a world): Edit Game Rules, difficulty with its
 * lock (native DifficultyButtons), and in singleplayer Game Mode and Allow Cheats, then Restrictions. Game rules need
 * game-master permission and are off in hardcore; the game rule editor needs a server with this add-on (it answers the
 * game-rule packets), otherwise the button is inactive with native's permission tooltip.
 */
public class WorldOptionsScreen extends Screen {
    private static final Component TITLE = Component.translatable("options.worldOptions.title");
    private static final Component ALLOW_COMMANDS = Component.translatable("selectWorld.allowCommands");
    private static final Component GAME_MODE = Component.translatable("selectWorld.gameMode");
    private static final Component GAME_RULES = Component.translatable("editGamerule.inGame.button");
    private static final Tooltip GAMERULES_DISABLED_TOOLTIP = Tooltip.create(Component.translatable("editGamerule.inGame.disabled.tooltip"));
    private static final Tooltip GAMERULES_DISABLED_HARDCORE_TOOLTIP = Tooltip.create(Component.translatable("editGamerule.inGame.disabled.hardcore.tooltip"));
    public static final Tooltip GAME_MODE_DISABLED_HARDCORE_TOOLTIP = Tooltip.create(Component.translatable("options.worldOptions.game_mode.disabled.tooltip"));
    private static final Tooltip GAME_MODE_DISABLED_OPERATOR_TOOLTIP = Tooltip.create(Component.translatable("options.worldOptions.game_mode.disabled.operator.tooltip"));
    public static final Tooltip ALLOW_COMMANDS_DISABLED_TOOLTIP = Tooltip.create(Component.translatable("options.worldOptions.allow_commands.disabled.tooltip"));
    private static final Component RESTRICTIONS = Component.translatable("restrictions_screen.button");
    private final Screen lastScreen;
    private final Level level;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    @Nullable
    private CycleButton<Difficulty> difficultyButton;
    @Nullable
    private LockIconButton lockButton;
    @Nullable
    private Button gameRulesButton;
    @Nullable
    private CycleButton<GameType> gameModeButton;
    private boolean hadGameMaster;

    public WorldOptionsScreen(Screen lastScreen, Level level) {
        super(TITLE);
        this.lastScreen = lastScreen;
        this.level = level;
    }

    @Override
    protected void init() {
        this.hadGameMaster = this.hasGameMaster();
        this.layout.addToHeader(new StringWidget(TITLE, this.font), LayoutSettings::alignHorizontallyCenter);
        GridLayout content = this.layout.addToContents(new GridLayout(0, 0));
        GridLayout.RowHelper grid = content.columnSpacing(8).rowSpacing(4).createRowHelper(2);
        IntegratedServer server = this.minecraft.getSingleplayerServer();
        grid.addChild(this.createGameRulesButton(server));
        grid.addChild(this.createDifficultyButtons());
        if (server != null) {
            grid.addChild(this.createGameModeButton(server));
            grid.addChild(this.createAllowCommandsButton(server));
        }
        grid.addChild(Button.builder(RESTRICTIONS, b -> this.minecraft.setScreen(new RestrictionsScreen(this, NativeChatAbilities.compute(this.minecraft)))).build());
        this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).width(200).build());
        this.layout.visitWidgets(widget -> {
            AbstractWidget added = this.addRenderableWidget(widget);
        });
        this.repositionElements();
    }

    /** Native DifficultyButtons.create. */
    private LayoutElement createDifficultyButtons() {
        this.difficultyButton = CycleButton.builder(Difficulty::getDisplayName)
            .withValues(Difficulty.values())
            .withInitialValue(this.level.getDifficulty())
            .create(0, 0, 150, 20, Component.translatable("options.difficulty"),
                (button, value) -> this.minecraft.getConnection().send(new ServerboundChangeDifficultyPacket(value)));
        this.lockButton = new LockIconButton(0, 0, button -> this.minecraft.setScreen(new ConfirmScreen(
            this::onLockCallback,
            Component.translatable("difficulty.lock.title"),
            Component.translatable("difficulty.lock.question", this.level.getLevelData().getDifficulty().getDisplayName()))));
        this.difficultyButton.setWidth(this.difficultyButton.getWidth() - this.lockButton.getWidth());
        this.refreshDifficulty();
        EqualSpacingLayout row = new EqualSpacingLayout(150, 0, EqualSpacingLayout.Orientation.HORIZONTAL);
        row.addChild(this.difficultyButton);
        row.addChild(this.lockButton);
        return row;
    }

    private void refreshDifficulty() {
        if (this.difficultyButton == null || this.lockButton == null) {
            return;
        }
        this.difficultyButton.setValue(this.level.getDifficulty());
        boolean locked = this.level.getLevelData().isDifficultyLocked() || this.level.getLevelData().isHardcore();
        boolean allowed = this.minecraft.hasSingleplayerServer();
        this.lockButton.setLocked(locked);
        this.lockButton.active = !locked && allowed;
        this.difficultyButton.active = !locked && allowed;
    }

    private void onLockCallback(boolean result) {
        this.minecraft.setScreen(this);
        if (result && this.lockButton != null && this.difficultyButton != null) {
            this.minecraft.getConnection().send(new ServerboundLockDifficultyPacket(true));
            this.lockButton.setLocked(true);
            this.lockButton.active = false;
            this.difficultyButton.active = false;
        }
    }

    private CycleButton<GameType> createGameModeButton(IntegratedServer server) {
        this.gameModeButton = CycleButton.builder(GameType::getShortDisplayName)
            .withValues(GameType.SURVIVAL, GameType.SPECTATOR, GameType.CREATIVE, GameType.ADVENTURE)
            .withInitialValue(server.getWorldData().getGameType())
            .create(0, 0, 150, 20, GAME_MODE, (button, value) -> server.execute(() -> setWorldGameType(server, value)));
        this.updateButton(this.gameModeButton, server, GAME_MODE_DISABLED_HARDCORE_TOOLTIP, GAME_MODE_DISABLED_OPERATOR_TOOLTIP, true);
        return this.gameModeButton;
    }

    /** Native IntegratedServer.setWorldGameType: the world's default game mode, applied to the players. */
    private static void setWorldGameType(IntegratedServer server, GameType mode) {
        server.setDefaultGameType(mode);
        boolean nativeOthers = com.coolfreeze23.vbparity.lclient.lan.NativeLan.on()
            && ((com.coolfreeze23.vbparity.lclient.lan.LanServer) server).vbp$hasGameTypeForOtherPlayers();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            // Native: other players keep the game mode chosen for them in the LAN options, if any.
            if (!nativeOthers || server.isSingleplayerOwner(player.getGameProfile())) {
                player.setGameMode(mode);
            }
        }
    }

    private CycleButton<Boolean> createAllowCommandsButton(IntegratedServer server) {
        CycleButton<Boolean> button = CycleButton.onOffBuilder(server.getWorldData().isAllowCommands())
            .create(0, 0, 150, 20, ALLOW_COMMANDS, (b, value) -> server.execute(() -> com.coolfreeze23.vbparity.vui.menu.NativeWorldSettings.setAllowCommands(server, value)));
        if (server.isHardcore() && (this.minecraft.player == null || !this.minecraft.player.hasPermissions(4))) {
            button.active = false;
            button.setTooltip(ALLOW_COMMANDS_DISABLED_TOOLTIP);
        }
        return button;
    }

    private Button createGameRulesButton(@Nullable IntegratedServer server) {
        this.gameRulesButton = Button.builder(GAME_RULES, b -> {
            if (this.minecraft.player != null) {
                this.minecraft.setScreen(new InWorldGameRulesScreen(this.minecraft.player.connection, this));
            }
        }).build();
        this.updateButton(this.gameRulesButton, server, GAMERULES_DISABLED_HARDCORE_TOOLTIP, GAMERULES_DISABLED_TOOLTIP, false);
        return this.gameRulesButton;
    }

    private boolean hasGameMaster() {
        return this.minecraft.player != null && this.minecraft.player.hasPermissions(2);
    }

    private void updateButton(@Nullable AbstractWidget widget, @Nullable IntegratedServer server, Tooltip hardcoreTooltip, Tooltip disabledTooltip,
                              boolean localOnly) {
        if (widget == null) {
            return;
        }
        boolean hardcore = server != null && server.isHardcore();
        boolean gameMaster = this.hasGameMaster();
        // The game rule editor talks to the server through the add-on's packets.
        boolean serverAnswers = localOnly || this.minecraft.getConnection() != null
            && this.minecraft.getConnection().hasChannel(NativeGameRules.Request.TYPE);
        widget.active = !hardcore && gameMaster && serverAnswers;
        widget.setTooltip(hardcore ? hardcoreTooltip : (gameMaster && serverAnswers ? null : disabledTooltip));
    }

    @Override
    public void tick() {
        // Native HasGamemasterPermissionReaction / HasDifficultyReaction.
        boolean gameMaster = this.hasGameMaster();
        if (gameMaster != this.hadGameMaster) {
            this.hadGameMaster = gameMaster;
            IntegratedServer server = this.minecraft.getSingleplayerServer();
            this.updateButton(this.gameRulesButton, server, GAMERULES_DISABLED_HARDCORE_TOOLTIP, GAMERULES_DISABLED_TOOLTIP, false);
            this.updateButton(this.gameModeButton, server, GAME_MODE_DISABLED_HARDCORE_TOOLTIP, GAME_MODE_DISABLED_OPERATOR_TOOLTIP, true);
            if (!gameMaster && !this.minecraft.hasSingleplayerServer()) {
                this.minecraft.setScreen(this.lastScreen);
                return;
            }
        }
        if (this.difficultyButton != null && this.difficultyButton.getValue() != this.level.getDifficulty()) {
            this.refreshDifficulty();
        }
    }

    @Override
    public void added() {
        this.refreshDifficulty();
    }

    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.lastScreen);
    }

    public static boolean isOpenFor(Minecraft minecraft) {
        return minecraft.screen instanceof WorldOptionsScreen;
    }
}
