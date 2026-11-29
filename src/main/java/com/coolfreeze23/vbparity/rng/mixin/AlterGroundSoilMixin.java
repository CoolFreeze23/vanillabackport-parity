package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.NativeSoilTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.treedecorators.AlterGroundDecorator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The #dirt split (see NativeSoilTags): podzol around giant spruces replaces #beneath_tree_podzol_replaceable, as native's rule provider. */
@Mixin(AlterGroundDecorator.class)
public abstract class AlterGroundSoilMixin {
    @WrapOperation(method = "placeBlockAt(Lnet/minecraft/world/level/levelgen/feature/treedecorators/TreeDecorator$Context;Lnet/minecraft/core/BlockPos;Lnet/neoforged/neoforge/event/level/AlterGroundEvent$StateProvider;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/Feature;isGrassOrDirt(Lnet/minecraft/world/level/LevelSimulatedReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean vbp$nativePodzolGround(LevelSimulatedReader level, BlockPos pos, Operation<Boolean> original) {
        if (NativeSoilTags.on()) {
            return level.isStateAtPosition(pos, state -> state.is(NativeSoilTags.BENEATH_TREE_PODZOL_REPLACEABLE));
        }
        return original.call(level, pos);
    }
}
