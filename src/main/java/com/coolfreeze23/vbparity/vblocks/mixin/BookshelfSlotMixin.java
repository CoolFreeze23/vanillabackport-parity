package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace A-NEW-10: native SelectableSlotContainer.getHitSlot (2 rows, 3 columns): row = section(1 - y, 2),
 * column = section(x, 3), section = clamp(floor(c * 16 / (16 / n)), 0, n - 1); 1.21.1 splits columns at 6/16 and
 * 11/16 and puts y = 0.5 in the top row.
 */
@Mixin(ChiseledBookShelfBlock.class)
public abstract class BookshelfSlotMixin {
    @Inject(method = "getHitSlot", at = @At("HEAD"), cancellable = true)
    private void vbp$evenThirds(BlockHitResult hit, BlockState state, CallbackInfoReturnable<OptionalInt> cir) {
        if (!ParityConfig.NATIVE_BOOKSHELF_SLOTS.get()) {
            return;
        }
        Direction face = state.getValue(HorizontalDirectionalBlock.FACING);
        Direction hitDirection = hit.getDirection();
        if (face != hitDirection) {
            cir.setReturnValue(OptionalInt.empty());
            return;
        }
        BlockPos hitBlock = hit.getBlockPos().relative(hitDirection);
        Vec3 relative = hit.getLocation().subtract(hitBlock.getX(), hitBlock.getY(), hitBlock.getZ());
        float x;
        float y = (float) relative.y();
        // if/else instead of an enum switch: javac would emit a synthetic $1 switch-map class, which Mixin 0.15 cannot load
        if (hitDirection == Direction.NORTH) {
            x = (float) (1.0 - relative.x());
        } else if (hitDirection == Direction.SOUTH) {
            x = (float) relative.x();
        } else if (hitDirection == Direction.WEST) {
            x = (float) relative.z();
        } else if (hitDirection == Direction.EAST) {
            x = (float) (1.0 - relative.z());
        } else {
            cir.setReturnValue(OptionalInt.empty());
            return;
        }
        int row = vbp$section(1.0F - y, 2);
        int column = vbp$section(x, 3);
        cir.setReturnValue(OptionalInt.of(column + row * 3));
    }

    @org.spongepowered.asm.mixin.Unique
    private static int vbp$section(float relative, int sections) {
        float pixel = relative * 16.0F;
        float size = 16.0F / sections;
        return Mth.clamp(Mth.floor(pixel / size), 0, sections - 1);
    }
}
