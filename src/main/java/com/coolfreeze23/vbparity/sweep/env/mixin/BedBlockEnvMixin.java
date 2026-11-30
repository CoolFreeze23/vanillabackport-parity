package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.BedRule;
import com.coolfreeze23.vbparity.sweep.env.EnvBeds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native BedBlock.useWithoutItem: the bed explodes when the {@code gameplay/bed_rule} at the head says {@code explodes},
 * after showing the rule's error message (1.21.1: when the dimension's bed_works is false).
 */
@Mixin(BedBlock.class)
public abstract class BedBlockEnvMixin {
    @WrapOperation(method = "useWithoutItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BedBlock;canSetSpawn(Lnet/minecraft/world/level/Level;)Z"))
    private boolean vbparity$explodes(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos,
                                      @Local(argsOnly = true) Player player) {
        BedRule rule = EnvBeds.rule(level, pos);
        if (rule == null) {
            return original.call(level);
        }
        if (rule.explodes()) {
            rule.errorMessage().ifPresent(message -> player.displayClientMessage(message, true));
            return false;
        }
        return true;
    }
}
