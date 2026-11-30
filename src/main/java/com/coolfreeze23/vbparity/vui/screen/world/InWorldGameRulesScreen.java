package com.coolfreeze23.vbparity.vui.screen.world;

import com.coolfreeze23.vbparity.vui.menu.NativeGameRules;
import com.mojang.serialization.Dynamic;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.LoadingDotsText;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Native 26.2 InWorldGameRulesScreen: asks the server for the current values (REQUEST_GAMERULE_VALUES), shows
 * "Retrieving game rules..." with loading dots until they arrive, then the game rule list (the same list as world
 * creation). Done sends only the changed rules (ServerboundSetGameRulePacket); Cancel or Escape with pending changes
 * asks before discarding them.
 */
public class InWorldGameRulesScreen extends EditGameRulesScreen {
    private static final Component PENDING_TEXT = Component.translatable("editGamerule.inGame.downloadingGamerules");
    private static final Component TITLE = Component.translatable("editGamerule.title");
    private final ClientPacketListener connection;
    private final Screen lastScreen;
    private final GameRules rules;
    private final Map<String, String> initialValues = new HashMap<>();
    private boolean receivedServerValues;
    private final HeaderAndFooterLayout pendingLayout = new HeaderAndFooterLayout(this);

    public InWorldGameRulesScreen(ClientPacketListener connection, Screen lastScreen) {
        this(connection, lastScreen, new GameRules(), new Consumer[1]);
    }

    @SuppressWarnings("unchecked")
    private InWorldGameRulesScreen(ClientPacketListener connection, Screen lastScreen, GameRules rules, Consumer<Optional<GameRules>>[] exit) {
        super(rules, result -> exit[0].accept(result));
        this.connection = connection;
        this.lastScreen = lastScreen;
        this.rules = rules;
        exit[0] = this::onExit;
        PacketDistributor.sendToServer(new NativeGameRules.Request());
    }

    @Override
    protected void init() {
        if (this.receivedServerValues) {
            super.init();
            return;
        }
        this.pendingLayout.addTitleHeader(TITLE, this.font);
        LinearLayout footer = this.pendingLayout.addToFooter(LinearLayout.horizontal().spacing(8));
        Button done = footer.addChild(Button.builder(CommonComponents.GUI_DONE, b -> this.onExit(Optional.of(this.rules))).build());
        done.active = false;
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose()).build());
        this.pendingLayout.visitWidgets(this::addRenderableWidget);
        this.pendingLayout.arrangeElements();
    }

    @Override
    protected void repositionElements() {
        if (this.receivedServerValues) {
            super.repositionElements();
        } else {
            this.pendingLayout.arrangeElements();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (!this.receivedServerValues) {
            // Native LoadingDotsWidget in the content area.
            int top = this.pendingLayout.getHeaderHeight();
            int centerY = top + this.pendingLayout.getContentHeight() / 2;
            graphics.drawCenteredString(this.font, PENDING_TEXT, this.width / 2, centerY - 9 - 1, -1);
            graphics.drawCenteredString(this.font, LoadingDotsText.get(net.minecraft.Util.getMillis()), this.width / 2, centerY + 5, -8355712);
        }
    }

    /** Native onGameRuleValuesUpdated: the first answer fills the rules and builds the list. */
    public void onGameRuleValuesUpdated(Map<String, String> values) {
        if (this.receivedServerValues) {
            return;
        }
        this.receivedServerValues = true;
        CompoundTag tag = new CompoundTag();
        values.forEach(tag::putString);
        this.rules.assignFrom(new GameRules(new Dynamic<>(NbtOps.INSTANCE, tag)), null);
        this.initialValues.putAll(NativeGameRules.values(this.rules));
        this.rebuildWidgets();
    }

    private List<NativeGameRules.Entry> changedEntries() {
        List<NativeGameRules.Entry> changed = new ArrayList<>();
        NativeGameRules.values(this.rules).forEach((rule, value) -> {
            String initial = this.initialValues.get(rule);
            if (initial != null && !initial.equals(value)) {
                changed.add(new NativeGameRules.Entry(rule, value));
            }
        });
        return changed;
    }

    private void onExit(Optional<GameRules> result) {
        if (result.isPresent()) {
            // Native onDone.
            List<NativeGameRules.Entry> changed = this.receivedServerValues ? this.changedEntries() : List.of();
            if (!changed.isEmpty()) {
                PacketDistributor.sendToServer(new NativeGameRules.SetRules(changed));
            }
            this.minecraft.setScreen(this.lastScreen);
        } else if (this.receivedServerValues && !this.changedEntries().isEmpty()) {
            this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
                if (confirmed) {
                    this.minecraft.setScreen(this.lastScreen);
                } else {
                    this.minecraft.setScreen(this);
                }
            }, Component.translatable("editGamerule.inGame.discardChanges.title"), Component.translatable("editGamerule.inGame.discardChanges.message")));
        } else {
            this.minecraft.setScreen(this.lastScreen);
        }
    }

    @Override
    public void tick() {
        // Native HasGamemasterPermissionReaction: losing game-master permission closes the editor.
        if (this.minecraft.player != null && !this.minecraft.player.hasPermissions(2)) {
            this.minecraft.setScreen(this.lastScreen);
        }
    }
}
