package com.coolfreeze23.vbparity.fmgmt.mixin;

import com.coolfreeze23.vbparity.fmgmt.ManagementHooks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-SERVER-21: the current game's {@code notification/gamerules/updated}, sent when a rule's value changes. */
@Mixin(GameRules.Value.class)
public abstract class GameRuleValueManagementMixin {
    @Shadow
    @Final
    protected GameRules.Type<?> type;

    @Inject(method = "onChanged", at = @At("HEAD"))
    private void vbp$notifyManagement(MinecraftServer server, CallbackInfo ci) {
        if (server != null && ManagementHooks.notificationManager() != null) {
            ManagementHooks.gameRuleChanged(this.type, (GameRules.Value<?>) (Object) this, server);
        }
    }
}
