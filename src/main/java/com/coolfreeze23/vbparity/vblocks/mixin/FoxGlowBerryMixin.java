package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.BlockInteractLoot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-D01: a fox picking glow berries uses native harvest/cave_vine loot too. */
@Mixin(targets = "net.minecraft.world.entity.animal.Fox$FoxEatBerriesGoal")
public abstract class FoxGlowBerryMixin {
    @WrapOperation(method = "pickGlowBerry", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/CaveVines;use(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult vbp$nativeHarvest(Entity entity, BlockState state, Level level, BlockPos pos, Operation<InteractionResult> original) {
        return ParityConfig.NATIVE_BLOCK_INTERACT_LOOT.get() ? BlockInteractLoot.caveVinesUse(entity, state, level, pos) : original.call(entity, state, level, pos);
    }
}
