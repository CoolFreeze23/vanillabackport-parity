package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.NativeRules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-08: native {@code ServerLevel.isAllowedToEnterPortal}: entering the Nether through a portal needs
 * {@code allow_entering_nether_using_portals}. The 1.21.1 dedicated {@code allow-nether} property still applies too.
 */
@Mixin(Entity.class)
public abstract class EntityNetherPortalRuleMixin {
    @WrapOperation(method = "handlePortal", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;isLevelEnabled(Lnet/minecraft/world/level/Level;)Z"))
    private boolean vbp$netherRule(MinecraftServer server, Level destination, Operation<Boolean> original) {
        return original.call(server, destination) && (destination.dimension() != Level.NETHER || NativeRules.netherPortals(server));
    }
}
