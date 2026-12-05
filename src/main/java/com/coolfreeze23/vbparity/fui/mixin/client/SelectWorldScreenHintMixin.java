package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.coolfreeze23.vbparity.fui.client.ScreenSearch;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-CLIENTUI-11: native SelectWorldScreen's search box shows the hint "Search..." (gray italic). */
@Mixin(SelectWorldScreen.class)
public abstract class SelectWorldScreenHintMixin {
    @Shadow
    protected EditBox searchBox;

    @Inject(method = "init", at = @At("TAIL"))
    private void vbp$searchHint(CallbackInfo ci) {
        if (FuiSwitches.screens() && this.searchBox != null) {
            this.searchBox.setHint(ScreenSearch.hint("gui.selectWorld.search"));
        }
    }
}
