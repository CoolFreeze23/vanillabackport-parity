package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.PortalTickets;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SYS-03: the shutdown removes tickets before the final save; the portal tickets are captured first. */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheClosingMixin {
    @Shadow
    @Final
    ServerLevel level;

    @Inject(method = "removeTicketsOnClosing", at = @At("HEAD"))
    private void vbp$capturePortalTickets(CallbackInfo ci) {
        PortalTickets.beforeClosing(this.level);
    }
}
