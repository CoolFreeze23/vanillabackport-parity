package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-11: native first-launch accessibility screen: under the text, a two-column grid (4 px cell padding) of
 * Narrator, Sounds (music-notes icon, opens the sound options), Accessibility and Language, instead of 1.21.1's single
 * column without Sounds.
 */
@Mixin(AccessibilityOnboardingScreen.class)
public abstract class AccessibilityOnboardingScreenNativeMixin extends Screen {
    @Unique
    private static final ResourceLocation VBP_MUSIC_NOTES = ResourceLocation.withDefaultNamespace("icon/music_notes");

    @Shadow
    @Final
    private Options options;
    @Shadow
    @Final
    private boolean narratorAvailable;
    @Shadow
    @Nullable
    private FocusableTextWidget textWidget;
    @Shadow
    @Final
    private HeaderAndFooterLayout layout;

    protected AccessibilityOnboardingScreenNativeMixin(Component title) {
        super(title);
    }

    @Shadow
    private void closeAndSetScreen(Screen screen) {
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("unchecked")
    private void vbp$nativeInit(CallbackInfo ci) {
        if (!FuiSwitches.screens()) {
            return;
        }
        ci.cancel();
        LinearLayout content = this.layout.addToContents(LinearLayout.vertical());
        content.defaultCellSetting().alignHorizontallyCenter().padding(4);
        this.textWidget = content.addChild(new FocusableTextWidget(this.width, this.title, this.font), settings -> settings.padding(8));
        GridLayout grid = content.addChild(new GridLayout());
        grid.defaultCellSetting().padding(4);
        GridLayout.RowHelper row = grid.createRowHelper(2);
        AbstractWidget narrator = this.options.narrator().createButton(this.options);
        if (narrator instanceof CycleButton<?> cycleButton) {
            this.narratorButton = (CycleButton<NarratorStatus>) cycleButton;
            this.narratorButton.active = this.narratorAvailable;
            row.addChild(this.narratorButton);
        }
        row.addChild(SpriteIconButton.builder(Component.translatable("options.sounds"),
                button -> this.closeAndSetScreen(new SoundOptionsScreen(this, this.options)), false)
            .width(150)
            .sprite(VBP_MUSIC_NOTES, 16, 16)
            .build());
        row.addChild(CommonButtons.accessibility(150,
            button -> this.closeAndSetScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)), false));
        row.addChild(CommonButtons.language(150,
            button -> this.closeAndSetScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())), false));
        this.layout.addToFooter(Button.builder(CommonComponents.GUI_CONTINUE, button -> this.onClose()).build());
        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }
}
