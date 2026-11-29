package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.npc.WanderingTraderSpawner;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-RD-04: native spawn spots use the trader's spawn heightmap (MOTION_BLOCKING_NO_LEAVES), not WORLD_SURFACE.
 * PAS-RD-07: native writes the delay reset (24000) and the chance reset after a spawn (25) to the saved data at once.
 */
@Mixin(WanderingTraderSpawner.class)
public abstract class WanderingTraderSpawnerMixin {
    @Shadow
    @Final
    private ServerLevelData serverLevelData;

    @ModifyArg(method = "findSpawnPositionNear", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/LevelReader;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"), index = 0)
    private Heightmap.Types vbp$spawnHeightmap(Heightmap.Types original) {
        return ParityConfig.NATIVE_WANDERING_TRADER_SPAWN.get() ? SpawnPlacements.getHeightmapType(EntityType.WANDERING_TRADER) : original;
    }

    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/npc/WanderingTraderSpawner;spawnDelay:I",
        opcode = Opcodes.PUTFIELD, ordinal = 1, shift = At.Shift.AFTER))
    private void vbp$saveDelayReset(CallbackInfoReturnable<Integer> cir) {
        if (ParityConfig.NATIVE_WANDERING_TRADER_SPAWN.get()) {
            this.serverLevelData.setWanderingTraderSpawnDelay(24000);
        }
    }

    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/npc/WanderingTraderSpawner;spawnChance:I",
        opcode = Opcodes.PUTFIELD, ordinal = 1, shift = At.Shift.AFTER))
    private void vbp$saveChanceReset(CallbackInfoReturnable<Integer> cir) {
        if (ParityConfig.NATIVE_WANDERING_TRADER_SPAWN.get()) {
            this.serverLevelData.setWanderingTraderSpawnChance(25);
        }
    }
}
