package com.coolfreeze23.vbparity.sulfur.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.blackgear.vanillabackport.core.VanillaBackport;
import com.coolfreeze23.vbparity.sulfur.TntExplodes;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * SULFUR-15: native SulfurCube reads the tnt_explodes gamerule where VB reads do_sulfur_cubes_explode (fuse explosion,
 * priming, flint and steel use). VB's config still gates the feature (both must allow it). When only the gamerule stops
 * it, the player sees native's "TNT explosions are disabled" instead of VB's message.
 */
@Mixin(SulfurCube.class)
public abstract class SulfurCubeTntRuleMixin {
    @ModifyExpressionValue(
        method = {"tickFuse", "primeTime", "mobInteract"},
        at = @At(value = "INVOKE", target = "Lcom/blackgear/platform/core/util/config/ConfigBuilder$ConfigValue;get()Ljava/lang/Object;", remap = false)
    )
    private Object vbp$tntExplodesRule(Object configAllows) {
        return (Boolean) configAllows && TntExplodes.explodes(((Entity) (Object) this).level());
    }

    @ModifyArg(
        method = "mobInteract",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"),
        index = 0
    )
    private Component vbp$nativeDisabledMessage(Component message) {
        return VanillaBackport.COMMON_CONFIG.doSulfurCubesExplode.get() ? Component.translatable("block.minecraft.tnt.disabled") : message;
    }
}
