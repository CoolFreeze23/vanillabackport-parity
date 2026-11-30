package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.objectweb.asm.Opcodes;

/**
 * Slimes and magma cubes as in the current game ({@code cubemob/Slime}, {@code AbstractCubeMob}):
 * <ul>
 * <li>HOS-C09 + HOS-C16 ({@code native_spawn_details}): the spawn rule checks Peaceful first (spawners fail on
 * Peaceful too) and the surface roll is one draw, {@code nextFloat() < 0.5 * moonBrightness}.</li>
 * <li>HOS-C15 ({@code native_spawn_details}): the size is rolled after {@code Mob.finalizeSpawn}'s draws.</li>
 * <li>HOS-C18 ({@code native_slime_squish}): {@code oSquish} keeps last tick's squish so it interpolates.</li>
 * </ul>
 */
@Mixin(Slime.class)
public abstract class SlimeMixin extends Mob {
    @Shadow
    public float squish;
    @Shadow
    public float oSquish;

    @Unique
    private float vbp$previousSquish;

    protected SlimeMixin(EntityType<? extends Mob> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract void setSize(int size, boolean resetHealth);

    @Inject(method = "checkSlimeSpawnRules", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeSpawnRules(EntityType<Slime> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.NATIVE_SPAWN_DETAILS.get()) {
            return;
        }
        if (level.getDifficulty() != Difficulty.PEACEFUL) {
            if (MobSpawnType.isSpawner(reason)) {
                cir.setReturnValue(checkMobSpawnRules(type, level, reason, pos, random));
                return;
            }
            if (level.getBiome(pos).is(BiomeTags.ALLOWS_SURFACE_SLIME_SPAWNS) && pos.getY() > 50 && pos.getY() < 70) {
                com.coolfreeze23.vbparity.sweep.env.EnvSystem env = level instanceof net.minecraft.world.level.Level lvl
                        ? com.coolfreeze23.vbparity.sweep.env.EnvRuntime.system(lvl)
                        : level instanceof net.minecraft.world.level.ServerLevelAccessor sla ? com.coolfreeze23.vbparity.sweep.env.EnvRuntime.system(sla.getLevel()) : null;
                // Native: gameplay/surface_slime_spawn_chance at the position (moon timeline: 0.5 x moon brightness).
                float surfaceSlimeSpawnChance = env != null
                        ? env.getValue(com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SURFACE_SLIME_SPAWN_CHANCE, pos)
                        : 0.5F * level.getMoonBrightness();
                if (random.nextFloat() < surfaceSlimeSpawnChance && level.getMaxLocalRawBrightness(pos) <= random.nextInt(8)) {
                    cir.setReturnValue(checkMobSpawnRules(type, level, reason, pos, random));
                    return;
                }
            }
            if (!(level instanceof WorldGenLevel worldGenLevel)) {
                cir.setReturnValue(false);
                return;
            }
            ChunkPos chunkPos = new ChunkPos(pos);
            boolean slimeChunk = WorldgenRandom.seedSlimeChunk(chunkPos.x, chunkPos.z, worldGenLevel.getSeed(), 987234911L).nextInt(10) == 0;
            if (random.nextInt(10) == 0 && slimeChunk && pos.getY() < 40) {
                cir.setReturnValue(checkMobSpawnRules(type, level, reason, pos, random));
                return;
            }
        }
        cir.setReturnValue(false);
    }

    @Inject(method = "finalizeSpawn", at = @At("HEAD"), cancellable = true)
    private void vbp$sizeAfterMobDraws(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                       @Nullable SpawnGroupData groupData, CallbackInfoReturnable<SpawnGroupData> cir) {
        if (!ParityConfig.NATIVE_SPAWN_DETAILS.get()) {
            return;
        }
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, groupData);
        RandomSource random = level.getRandom();
        int sizeScale = random.nextInt(3);
        if (sizeScale < 2 && random.nextFloat() < 0.5F * difficulty.getSpecialMultiplier()) {
            sizeScale++;
        }
        this.setSize(1 << sizeScale, true);
        cir.setReturnValue(data);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void vbp$rememberSquish(CallbackInfo ci) {
        this.vbp$previousSquish = this.squish;
    }

    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/monster/Slime;oSquish:F",
        opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void vbp$interpolateSquish(CallbackInfo ci) {
        if (ParityConfig.NATIVE_SLIME_SQUISH.get()) {
            this.oSquish = this.vbp$previousSquish;
        }
    }
}
