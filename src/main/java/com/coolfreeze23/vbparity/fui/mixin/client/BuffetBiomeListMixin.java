package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** FIN-CLIENTUI-11: native CreateBuffetWorldScreen.BiomeList rows are 15 px high (1.21.1: 16). */
@Mixin(targets = "net.minecraft.client.gui.screens.CreateBuffetWorldScreen$BiomeList")
public abstract class BuffetBiomeListMixin {
    @ModifyArg(method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ObjectSelectionList;<init>(Lnet/minecraft/client/Minecraft;IIII)V"),
        index = 4)
    private static int vbp$rowHeight(int itemHeight) {
        return FuiSwitches.screens() ? 15 : itemHeight;
    }
}
