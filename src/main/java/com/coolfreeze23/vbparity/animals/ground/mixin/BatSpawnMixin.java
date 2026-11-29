package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-GW-02: native bat spawn rule: below the world surface, on #bats_spawnable_on, no Halloween bonus. */
@Mixin(Bat.class)
public abstract class BatSpawnMixin {
    @Unique
    private static final TagKey<Block> VBP_BATS_SPAWNABLE_ON = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("bats_spawnable_on"));

    @Inject(method = "checkBatSpawnRules", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeRules(EntityType<Bat> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.NATIVE_BAT_SPAWNING.get()) {
            return;
        }
        if (pos.getY() >= level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos).getY()) {
            cir.setReturnValue(false);
        } else if (random.nextBoolean()) {
            cir.setReturnValue(false);
        } else if (level.getMaxLocalRawBrightness(pos) > random.nextInt(4)) {
            cir.setReturnValue(false);
        } else {
            cir.setReturnValue(level.getBlockState(pos.below()).is(VBP_BATS_SPAWNABLE_ON) && Mob.checkMobSpawnRules(type, level, spawnType, pos, random));
        }
    }
}
