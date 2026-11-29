package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-R02: native TripWireBlock. entityInside presses with the entity that touched it (List.of(entity)) unless a
 * tick is already pending, and a release schedules a 0-tick recheck that keeps the wire from being pressed again
 * until it has run.
 */
@Mixin(TripWireBlock.class)
public abstract class TripWireMixin {
    @Shadow
    private void updateSource(Level level, BlockPos pos, BlockState state) {
        throw new AssertionError();
    }

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeEntityInside(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_TRIPWIRE.get()) {
            return;
        }
        ci.cancel();
        if (!level.isClientSide && !state.getValue(TripWireBlock.POWERED) && !level.getBlockTicks().hasScheduledTick(pos, (Block) (Object) this)) {
            this.vbp$checkPressed(level, pos, List.of(entity));
        }
    }

    @Inject(method = "checkPressed", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeCheckPressed(Level level, BlockPos pos, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_TRIPWIRE.get()) {
            return;
        }
        ci.cancel();
        BlockState state = level.getBlockState(pos);
        this.vbp$checkPressed(level, pos, level.getEntities(null, state.getShape(level, pos).bounds().move(pos)));
    }

    @Unique
    private void vbp$checkPressed(Level level, BlockPos pos, List<? extends Entity> entities) {
        BlockState state = level.getBlockState(pos);
        boolean wasPressed = state.getValue(TripWireBlock.POWERED);
        boolean shouldBePressed = false;
        for (Entity entity : entities) {
            if (!entity.isIgnoringBlockTriggers()) {
                shouldBePressed = true;
                break;
            }
        }
        if (shouldBePressed != wasPressed) {
            state = state.setValue(TripWireBlock.POWERED, shouldBePressed);
            level.setBlock(pos, state, 3);
            this.updateSource(level, pos, state);
        }
        if (shouldBePressed) {
            level.scheduleTick(new BlockPos(pos), (Block) (Object) this, 10);
        } else if (wasPressed) {
            level.scheduleTick(new BlockPos(pos), (Block) (Object) this, 0);
        }
    }
}
