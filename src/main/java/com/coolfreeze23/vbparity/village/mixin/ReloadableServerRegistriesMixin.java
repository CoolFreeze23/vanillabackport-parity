package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.village.RebalanceChestLoot;
import java.util.concurrent.Executor;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Notes which chest tables of this loot reload come from the trade_rebalance pack (RebalanceChestLoot). */
@Mixin(ReloadableServerRegistries.class)
public abstract class ReloadableServerRegistriesMixin {
    @Inject(method = "reload", at = @At("HEAD"))
    private static void vbp$noteRebalanceTables(LayeredRegistryAccess<RegistryLayer> registries, ResourceManager resources, Executor executor,
                                                CallbackInfoReturnable<?> cir) {
        RebalanceChestLoot.beginReload(resources);
    }
}
