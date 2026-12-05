package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * FIN-WORLDGEN-02. ContainerComponentManipulators.CHARGED_PROJECTILES (the third anonymous class): native
 * ChargedProjectiles.ofNonEmpty drops empty stacks and keeps at most 1024.
 */
@Mixin(targets = "net.minecraft.world.level.storage.loot.ContainerComponentManipulators$3")
public abstract class ChargedProjectilesContentsMixin {
    @ModifyVariable(
        method = "setContents(Lnet/minecraft/world/item/component/ChargedProjectiles;Ljava/util/stream/Stream;)Lnet/minecraft/world/item/component/ChargedProjectiles;",
        at = @At("HEAD"), argsOnly = true)
    private Stream<ItemStack> vbp$nonEmpty(Stream<ItemStack> contents) {
        return ParityConfig.on(ParityConfig.NATIVE_CHARGED_PROJECTILE_CONTENTS) ? contents.filter(s -> !s.isEmpty()).limit(1024L) : contents;
    }
}
