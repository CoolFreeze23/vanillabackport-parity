package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace A-NEW-7 (native_vanilla_quirks): native CampfireBlock.isSmokeyPos reads each scanned block's collision shape
 * at the hive position (vanilla MC-201374, which NeoForge fixes); this matters for position-offset shapes such as
 * bamboo and pointed dripstone.
 */
@Mixin(CampfireBlock.class)
public abstract class VanillaQuirksMixins {
    @WrapOperation(method = "isSmokeyPos", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private static VoxelShape vbp$hivePosition(BlockState state, BlockGetter getter, BlockPos scanned, CollisionContext context, Operation<VoxelShape> original,
                                              @Local(argsOnly = true) BlockPos hivePos) {
        return original.call(state, getter, ParityConfig.NATIVE_VANILLA_QUIRKS.get() ? hivePos : scanned, context);
    }
}
