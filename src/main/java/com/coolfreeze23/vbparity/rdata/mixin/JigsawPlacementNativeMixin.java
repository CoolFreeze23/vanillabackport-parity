package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeJigsaw;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-S04: (1) with a native object-form {@code max_distance_from_center}, the vertical half of the jigsaw search box
 * uses its {@code vertical} value, as native {@code MaxDistance.vertical()}; (3) a start piece that reaches into the
 * structure's {@code dimension_padding} is not placed, as native {@code isStartTooCloseToWorldHeightLimits}.
 */
@Mixin(JigsawPlacement.class)
public abstract class JigsawPlacementNativeMixin {
    /** Lambda int arguments: 0 maxDepth, 1 centerX, 2 maxDistanceFromCenter, 3 centerY, 4 centerZ (checked in the bytecode). */
    @WrapOperation(method = "lambda$addPieces$2", at = @At(value = "NEW", target = "(DDDDDD)Lnet/minecraft/world/phys/AABB;"))
    private static AABB vbp$verticalDistance(double x1, double y1, double z1, double x2, double y2, double z2, Operation<AABB> original,
                                             @Local(argsOnly = true, ordinal = 3) int centerY,
                                             @Local(argsOnly = true) LevelHeightAccessor height, @Local(argsOnly = true) DimensionPadding padding) {
        Integer vertical = NativeJigsaw.ASSEMBLING_VERTICAL.get();
        if (vertical != null) {
            y1 = Math.max(centerY - vertical, height.getMinBuildHeight() + padding.bottom());
            y2 = Math.min(centerY + vertical + 1, height.getMaxBuildHeight() - padding.top());
        }
        return original.call(x1, y1, z1, x2, y2, z2);
    }

    @Inject(method = "addPieces(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;Lnet/minecraft/core/Holder;Ljava/util/Optional;ILnet/minecraft/core/BlockPos;ZLjava/util/Optional;ILnet/minecraft/world/level/levelgen/structure/pools/alias/PoolAliasLookup;Lnet/minecraft/world/level/levelgen/structure/pools/DimensionPadding;Lnet/minecraft/world/level/levelgen/structure/templatesystem/LiquidSettings;)Ljava/util/Optional;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/PoolElementStructurePiece;move(III)V", shift = At.Shift.AFTER, ordinal = 0),
        cancellable = true)
    private static void vbp$startPadding(CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir, @Local PoolElementStructurePiece centerPiece,
                                         @Local(argsOnly = true) Structure.GenerationContext context, @Local(argsOnly = true) DimensionPadding padding) {
        if (!ParityConfig.on(ParityConfig.NATIVE_JIGSAW_PADDING_CHECK) || padding == DimensionPadding.ZERO) {
            return;
        }
        LevelHeightAccessor height = context.heightAccessor();
        BoundingBox box = centerPiece.getBoundingBox();
        // native: minY + bottom and maxY - top, with native getMaxY() = 1.21.1 getMaxBuildHeight() - 1
        if (box.minY() < height.getMinBuildHeight() + padding.bottom() || box.maxY() > height.getMaxBuildHeight() - 1 - padding.top()) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
