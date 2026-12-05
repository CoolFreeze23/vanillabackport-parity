package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-RENDER-13: the clock shows the time only in the overworld (native items/clock.json selects on
 * {@code context_dimension == minecraft:overworld}); in every other dimension, natural or not, it spins.
 */
@Mixin(targets = "net.minecraft.client.renderer.item.ItemProperties$1")
public abstract class ClockPropertyNativeMixin {
    @ModifyExpressionValue(
        method = "unclampedCall(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/entity/LivingEntity;I)F",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;natural()Z")
    )
    private boolean vbp$overworldOnly(boolean natural, @Local(argsOnly = true) ClientLevel level) {
        return FRender.clockDimension() ? level.dimension() == Level.OVERWORLD : natural;
    }
}
