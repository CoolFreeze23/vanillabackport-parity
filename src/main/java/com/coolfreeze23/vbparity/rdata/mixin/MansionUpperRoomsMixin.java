package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * DATA-S01: the woodland mansion's second and third floors (the third inherits the method) pick a 1x1 room with
 * {@code nextInt(5)}, as natively, so room {@code 1x1_b5} (the allium greenhouse) generates. Same single draw, wider bound.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.structures.WoodlandMansionPieces$SecondFloorRoomCollection")
public abstract class MansionUpperRoomsMixin {
    @ModifyConstant(method = "get1x1", constant = @Constant(intValue = 4))
    private int vbp$fiveRooms(int bound) {
        return ParityConfig.on(ParityConfig.NATIVE_MANSION_ROOMS) ? 5 : bound;
    }
}
