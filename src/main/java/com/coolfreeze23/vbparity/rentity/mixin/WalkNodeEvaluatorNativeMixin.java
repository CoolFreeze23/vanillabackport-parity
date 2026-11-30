package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native WalkNodeEvaluator (also used by the amphibious and fly evaluators):
 * <ul>
 * <li>RES-ENT-N04: a mob wider than 1.0 may not step diagonally when either side node costs more than 0.</li>
 * <li>RES-ENT-N05: a large mob (entityWidth > 1) next to costlier cells than its own pays at most the
 * BIG_MOBS_CLOSE_TO_DANGER malus 4. PathType cannot be extended on NeoForge 21.1, so BREACH stands in: its default
 * malus is the same 4.0, only SwimNodeEvaluator produces or reads it, and no mob sets a BREACH malus.</li>
 * <li>RES-ENT-N08: NeoForge's fluid adjacency hook makes every node beside a block that holds water a water border.
 * Natively only a neighbour whose own path type is WATER does; vanilla water skips the hook (modded fluids keep it).</li>
 * </ul>
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorNativeMixin extends NodeEvaluator {
    @Shadow
    public abstract Set<PathType> getPathTypeWithinMobBB(PathfindingContext context, int x, int y, int z);

    @ModifyReturnValue(method = "isDiagonalValid(Lnet/minecraft/world/level/pathfinder/Node;Lnet/minecraft/world/level/pathfinder/Node;Lnet/minecraft/world/level/pathfinder/Node;)Z",
        at = @At("RETURN"))
    private boolean vbp$bigMobDiagonal(boolean valid, Node root, @Nullable Node xNode, @Nullable Node zNode) {
        return valid && !(REntity.on(ParityConfig.NATIVE_BIG_MOB_PATHS) && this.mob.getBbWidth() > 1.0F
            && (xNode.costMalus > 0.0F || zNode.costMalus > 0.0F));
    }

    @Inject(method = "getPathTypeOfMob(Lnet/minecraft/world/level/pathfinder/PathfindingContext;IIILnet/minecraft/world/entity/Mob;)Lnet/minecraft/world/level/pathfinder/PathType;",
        at = @At("HEAD"), cancellable = true)
    private void vbp$nativePathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob, CallbackInfoReturnable<PathType> cir) {
        if (this.entityWidth <= 1 || !REntity.on(ParityConfig.NATIVE_BIG_MOB_PATHS)) {
            return; // the 1.21.1 body equals native for small mobs
        }
        Set<PathType> blockTypes = this.getPathTypeWithinMobBB(context, x, y, z);
        if (blockTypes.size() == 1) {
            cir.setReturnValue(blockTypes.iterator().next());
            return;
        }
        if (blockTypes.contains(PathType.FENCE)) {
            cir.setReturnValue(PathType.FENCE);
            return;
        }
        if (blockTypes.contains(PathType.UNPASSABLE_RAIL)) {
            cir.setReturnValue(PathType.UNPASSABLE_RAIL);
            return;
        }
        PathType highestType = PathType.BLOCKED;
        float highestMalus = mob.getPathfindingMalus(highestType);
        for (PathType pathType : blockTypes) {
            float malus = mob.getPathfindingMalus(pathType);
            if (malus < 0.0F) {
                cir.setReturnValue(pathType);
                return;
            }
            if (malus >= highestMalus) {
                highestMalus = malus;
                highestType = pathType;
            }
        }
        PathType current = this.getPathType(context, x, y, z);
        boolean cheaper = mob.getPathfindingMalus(current) < highestMalus;
        boolean cap = cheaper && mob.getPathfindingMalus(PathType.BREACH) < highestMalus;
        cir.setReturnValue(cap ? PathType.BREACH : highestType);
    }

    @WrapOperation(method = "checkNeighbourBlocks", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/material/FluidState;getAdjacentBlockPathType(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/level/pathfinder/PathType;)Lnet/minecraft/world/level/pathfinder/PathType;"))
    private static PathType vbp$noWaterAdjacency(FluidState fluid, BlockGetter level, BlockPos pos, Mob mob, PathType type, Operation<PathType> original) {
        if (fluid.getFluidType() == NeoForgeMod.WATER_TYPE.value() && REntity.on(ParityConfig.NATIVE_NEIGHBOUR_PATH_TYPES)) {
            return null;
        }
        return original.call(fluid, level, pos, mob, type);
    }
}
