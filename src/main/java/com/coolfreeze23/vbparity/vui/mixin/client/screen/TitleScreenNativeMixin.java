package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import com.mojang.realmsclient.gui.screens.RealmsNotificationsScreen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 TitleScreen layout: the menu starts at height/4 + 48; under Singleplayer / Multiplayer / Realms (and
 * NeoForge's Mods button: the menu then starts 22 px higher so the rows below stay in native's place) comes a row of 20 px icon buttons laid out for three slots
 * (Friends, Language, Accessibility) and then Options | Quit. Native's Friends slot stays empty: this game has no Xbox
 * social service for it, so Language and Accessibility keep native's second and third positions.
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenNativeMixin extends Screen {
    @Shadow
    @Final
    private static Component COPYRIGHT_TEXT;
    @Shadow
    @Nullable
    private SplashRenderer splash;
    @Shadow
    @Nullable
    private RealmsNotificationsScreen realmsNotificationsScreen;

    @Shadow
    protected abstract boolean realmsNotificationsEnabled();

    @Shadow
    protected abstract void createNormalMenuOptions(int y, int rowHeight);

    @Shadow
    protected abstract void createDemoMenuOptions(int y, int rowHeight);

    protected TitleScreenNativeMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeLayout(CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        ci.cancel();
        if (this.splash == null) {
            this.splash = this.minecraft.getSplashManager().getSplash();
        }
        int copyrightWidth = this.font.width(COPYRIGHT_TEXT);
        int copyrightX = this.width - copyrightWidth - 2;
        // NeoForge's Mods button adds a row (22 px, NeoForge's own shift): the menu starts that much higher so the
        // icon row and Options | Quit stay where native puts them and fit a 240 px tall screen.
        int topPos = this.height / 4 + 48 - (this.minecraft.isDemo() ? 0 : 22);
        if (this.minecraft.isDemo()) {
            this.createDemoMenuOptions(topPos, 24);
            topPos += 24;
        } else {
            this.createNormalMenuOptions(topPos, 24);
            topPos += 48;
            this.addRenderableWidget(new net.neoforged.neoforge.client.gui.widget.ModsButton(Button.builder(Component.translatable("fml.menu.mods"),
                    b -> this.minecraft.setScreen(new net.neoforged.neoforge.client.gui.ModListScreen(this)))
                .pos(this.width / 2 - 100, topPos + 24).size(200, 20)));
            topPos += 22;
        }
        topPos += 24;
        SpriteIconButton language = this.addRenderableWidget(CommonButtons.language(20,
            b -> this.minecraft.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())), true));
        language.setPosition(this.vbp$horizontalPosition(2, 3, 20), topPos);
        SpriteIconButton accessibility = this.addRenderableWidget(CommonButtons.accessibility(20,
            b -> this.minecraft.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)), true));
        accessibility.setPosition(this.vbp$horizontalPosition(3, 3, 20), topPos);
        topPos += 24;
        this.addRenderableWidget(Button.builder(Component.translatable("menu.options"),
            b -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options))).bounds(this.width / 2 - 100, topPos, 98, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("menu.quit"), b -> this.minecraft.stop())
            .bounds(this.width / 2 + 2, topPos, 98, 20).build());
        this.addRenderableWidget(new PlainTextButton(copyrightX, this.height - 10, copyrightWidth, 10, COPYRIGHT_TEXT,
            b -> this.minecraft.setScreen(new CreditsAndAttributionScreen(this)), this.font));
        if (this.realmsNotificationsScreen == null) {
            this.realmsNotificationsScreen = new RealmsNotificationsScreen();
        }
        if (this.realmsNotificationsEnabled()) {
            this.realmsNotificationsScreen.init(this.minecraft, this.width, this.height);
        }
    }

    /** Native TitleScreen.getHorizontalPosition. */
    private int vbp$horizontalPosition(int currentButton, int numberOfButtons, int buttonWidth) {
        int totalWidth = numberOfButtons * buttonWidth + (numberOfButtons - 1) * 4;
        return this.width / 2 - totalWidth / 2 + (currentButton - 1) * (buttonWidth + 4);
    }
}
