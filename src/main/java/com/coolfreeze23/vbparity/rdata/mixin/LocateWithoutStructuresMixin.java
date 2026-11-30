package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-F04: the generator's structure search finds nothing when the world was created without structures, as natively.
 * {@code /locate structure} calls the generator directly, so 1.21.1 reported predicted starts that never generate.
 */
@Mixin(ChunkGenerator.class)
public abstract class LocateWithoutStructuresMixin {
    @Inject(method = "findNearestMapStructure", at = @At("HEAD"), cancellable = true)
    private void vbp$noStructures(ServerLevel level, HolderSet<Structure> structures, BlockPos pos, int radius, boolean skipKnown,
                                  CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> cir) {
        if (ParityConfig.on(ParityConfig.NATIVE_LOCATE_WITHOUT_STRUCTURES)
            && !level.getServer().getWorldData().worldGenOptions().generateStructures()) {
            cir.setReturnValue(null);
        }
    }
}
