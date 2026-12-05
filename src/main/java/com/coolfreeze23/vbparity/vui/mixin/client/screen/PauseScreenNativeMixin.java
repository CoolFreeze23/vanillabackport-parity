package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.ServerLinksScreen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerLinks;
import net.minecraft.util.CommonLinks;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 PauseScreen menu: Return to Game, Advancements | Statistics, then one centred row of 20 px icon buttons
 * (Report Bugs, Give Feedback, Player Reporting — inactive with "no players" in singleplayer without other players;
 * native's Friends button is left out, as this game has no Xbox social service behind it), the server-links button,
 * Options (next to Open to LAN in a singleplayer world, which opens the native LAN options screen while
 * native_multiplayer_options is on; else full width), NeoForge's Mods button, and
 * Disconnect / Save and Quit.
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenNativeMixin extends Screen {
    @Shadow
    @Final
    private static Component RETURN_TO_GAME;
    @Shadow
    @Final
    private static Component ADVANCEMENTS;
    @Shadow
    @Final
    private static Component STATS;
    @Shadow
    @Final
    private static Component SEND_FEEDBACK;
    @Shadow
    @Final
    private static Component REPORT_BUGS;
    @Shadow
    @Final
    private static Component SERVER_LINKS;
    @Shadow
    @Final
    private static Component OPTIONS;
    @Shadow
    @Final
    private static Component SHARE_TO_LAN;
    @Shadow
    @Final
    private static Component PLAYER_REPORTING;
    @Shadow
    @Final
    private static Component RETURN_TO_MENU;
    @Shadow
    @Nullable
    private Button disconnectButton;

    @Shadow
    protected abstract Button openScreenButton(Component message, Supplier<Screen> screenSupplier);

    @Shadow
    protected abstract void onDisconnect();

    protected PauseScreenNativeMixin(Component title) {
        super(title);
    }

    @Inject(method = "createPauseMenu", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeMenu(CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        ci.cancel();
        GridLayout grid = new GridLayout();
        grid.defaultCellSetting().padding(4, 4, 4, 0);
        GridLayout.RowHelper helper = grid.createRowHelper(2);
        helper.addChild(Button.builder(RETURN_TO_GAME, b -> {
            this.minecraft.setScreen(null);
            this.minecraft.mouseHandler.grabMouse();
        }).width(204).build(), 2, grid.newCellSettings().paddingTop(50));
        helper.addChild(this.openScreenButton(ADVANCEMENTS, () -> new AdvancementsScreen(this.minecraft.player.connection.getAdvancements(), this)));
        helper.addChild(this.openScreenButton(STATS, () -> new StatsScreen(this, this.minecraft.player.getStats())));
        LinearLayout icons = LinearLayout.horizontal().spacing(4);
        SpriteIconButton reportBugs = icon(REPORT_BUGS, ConfirmLinkScreen.confirmLink(this, CommonLinks.SNAPSHOT_BUGS_FEEDBACK), "pause_menu/bug");
        reportBugs.active = !SharedConstants.getCurrentVersion().getDataVersion().isSideSeries();
        icons.addChild(reportBugs);
        icons.addChild(icon(SEND_FEEDBACK, ConfirmLinkScreen.confirmLink(this,
            SharedConstants.getCurrentVersion().isStable() ? CommonLinks.RELEASE_FEEDBACK : CommonLinks.SNAPSHOT_FEEDBACK), "pause_menu/social_interactions"));
        SpriteIconButton reporting = icon(PLAYER_REPORTING, b -> this.minecraft.setScreen(new SocialInteractionsScreen(this)), "pause_menu/player_reporting");
        IntegratedServer server = this.minecraft.getSingleplayerServer();
        if (server != null && this.minecraft.player != null) {
            boolean others = this.minecraft.player.connection.getOnlinePlayerIds().stream().anyMatch(id -> !id.equals(this.minecraft.player.getUUID()));
            if (!others) {
                reporting.active = false;
                reporting.setTooltip(Tooltip.create(Component.translatable("menu.playerReporting.no_players")));
            }
        }
        icons.addChild(reporting);
        helper.addChild(icons, 2, grid.newCellSettings().alignHorizontallyCenter());
        ServerLinks links = this.minecraft.player.connection.serverLinks();
        // FIN-SERVER-23: with the server's dialog menus, native getCustomAdditions picks the button.
        java.util.Optional<com.coolfreeze23.vbparity.systems.command.dialog.Dialog> addition =
            com.coolfreeze23.vbparity.fnet.client.FnetClient.pauseDialog(!links.isEmpty());
        if (addition != null) {
            addition.ifPresent(dialog -> helper.addChild(Button.builder(dialog.common().computeExternalTitle(),
                    b -> com.coolfreeze23.vbparity.fnet.client.FnetClient.showDialog(dialog, this)).width(204)
                .tooltip(Tooltip.create(Component.translatable("menu.custom_options.tooltip"))).build(), 2));
        } else if (!links.isEmpty()) {
            helper.addChild(Button.builder(SERVER_LINKS, b -> this.minecraft.setScreen(new ServerLinksScreen(this, links))).width(204)
                .tooltip(Tooltip.create(Component.translatable("menu.custom_options.tooltip"))).build(), 2);
        }
        if (server != null && com.coolfreeze23.vbparity.lclient.lan.NativeLan.on()) {
            // Native: Options next to Open to LAN in every singleplayer world, published or not (MultiplayerOptionsScreen).
            helper.addChild(this.openScreenButton(OPTIONS, () -> new OptionsScreen(this, this.minecraft.options)));
            helper.addChild(this.openScreenButton(SHARE_TO_LAN, () -> new com.coolfreeze23.vbparity.lclient.client.MultiplayerOptionsScreen(this)));
        } else if (server != null && !server.isPublished()) {
            helper.addChild(this.openScreenButton(OPTIONS, () -> new OptionsScreen(this, this.minecraft.options)));
            helper.addChild(this.openScreenButton(SHARE_TO_LAN, () -> new ShareToLanScreen(this)));
        } else {
            helper.addChild(Button.builder(OPTIONS, b -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options))).width(204).build(), 2);
        }
        helper.addChild(Button.builder(Component.translatable("fml.menu.mods"),
            b -> this.minecraft.setScreen(new net.neoforged.neoforge.client.gui.ModListScreen(this))).width(204).build(), 2);
        Component disconnect = this.minecraft.isLocalServer() ? RETURN_TO_MENU : net.minecraft.network.chat.CommonComponents.GUI_DISCONNECT;
        this.disconnectButton = helper.addChild(Button.builder(disconnect, b -> {
            b.active = false;
            this.minecraft.getReportingContext().draftReportHandled(this.minecraft, this, this::onDisconnect, true);
        }).width(204).build(), 2);
        grid.arrangeElements();
        FrameLayout.alignInRectangle(grid, 0, 0, this.width, this.height, 0.5F, 0.25F);
        grid.visitWidgets(this::addRenderableWidget);
    }

    private static SpriteIconButton icon(Component message, Button.OnPress onPress, String sprite) {
        SpriteIconButton button = SpriteIconButton.builder(message, onPress, true).width(20)
            .sprite(ResourceLocation.withDefaultNamespace(sprite), 15, 15).build();
        // Native .withTootip(): the label as the tooltip.
        button.setTooltip(Tooltip.create(message));
        return button;
    }
}
