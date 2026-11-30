package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Native LocalPlayer: the double-tap sprint window is the "Sprint Window" option (default 7, the 1.21.1 constant). */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSprintWindowMixin {
    @ModifyConstant(method = "aiStep", constant = @Constant(intValue = 7))
    private int vbp$sprintWindow(int ticks) {
        return NativeOptions.on() ? NativeOptions.SPRINT_WINDOW.get() : ticks;
    }
}
