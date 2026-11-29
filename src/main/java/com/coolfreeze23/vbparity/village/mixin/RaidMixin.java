package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.village.OminousBanners;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-RD-01: native (26.2) wave spawn positions ({@code findRandomSpawnPos} / {@code getValidSpawnPos}, 6 attempts).
 * PAS-RD-03 / HOS-I03: a captain removed from the raid (too far, other dimension, unloaded, idle) also leaves the leader
 * slot, so another raider of the wave can take the banner (the only hook for this; native_raid_leader_cleanup).
 * PAS-RD-08 / HOS-I11: the ominous banner has the plain name and Uncommon rarity (the only hook; see OminousBanners).
 */
@Mixin(Raid.class)
public abstract class RaidMixin {
    @Shadow
    @Final
    private RandomSource random;
    @Shadow
    private int raidCooldownTicks;
    @Shadow
    private BlockPos center;
    @Shadow
    @Final
    private ServerLevel level;

    @Shadow
    public abstract void removeLeader(int wave);

    /** Native {@code Raid.findRandomSpawnPos(ServerLevel, int)}: the radius shrinks with the seconds left. */
    @Unique
    @Nullable
    private BlockPos vbp$nativeFindRandomSpawnPos(int maxTries) {
        int secondsRemaining = this.raidCooldownTicks / 20;
        float howFar = 0.22F * secondsRemaining - 0.24F;
        BlockPos.MutableBlockPos spawnPos = new BlockPos.MutableBlockPos();
        float startAngle = this.random.nextFloat() * (float) (Math.PI * 2);
        SpawnPlacementType placement = SpawnPlacements.getPlacementType(EntityType.RAVAGER);
        for (int i = 0; i < maxTries; i++) {
            float angle = startAngle + (float) Math.PI * i / 8.0F;
            int spawnX = this.center.getX() + Mth.floor(Mth.cos(angle) * 32.0F * howFar) + this.random.nextInt(3) * Mth.floor(howFar);
            int spawnZ = this.center.getZ() + Mth.floor(Mth.sin(angle) * 32.0F * howFar) + this.random.nextInt(3) * Mth.floor(howFar);
            int spawnY = this.level.getHeight(Heightmap.Types.WORLD_SURFACE, spawnX, spawnZ);
            if (Mth.abs(spawnY - this.center.getY()) <= 96) {
                spawnPos.set(spawnX, spawnY, spawnZ);
                if (!this.level.isVillage(spawnPos) || secondsRemaining <= 7) {
                    if (this.level.hasChunksAt(spawnPos.getX() - 10, spawnPos.getZ() - 10, spawnPos.getX() + 10, spawnPos.getZ() + 10)
                        && this.level.isPositionEntityTicking(spawnPos)
                        && (placement.isSpawnPositionOk(this.level, spawnPos, EntityType.RAVAGER)
                            || this.level.getBlockState(spawnPos.below()).is(Blocks.SNOW) && this.level.getBlockState(spawnPos).isAir())) {
                        return spawnPos;
                    }
                }
            }
        }
        return null;
    }

    @Inject(method = "findRandomSpawnPos", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSpawnPos(int offsetMultiplier, int maxTry, CallbackInfoReturnable<BlockPos> cir) {
        if (ParityConfig.NATIVE_RAID_SPAWN_POSITION.get()) {
            cir.setReturnValue(this.vbp$nativeFindRandomSpawnPos(maxTry));
        }
    }

    @Inject(method = "getValidSpawnPos", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeValidSpawnPos(int offsetMultiplier, CallbackInfoReturnable<Optional<BlockPos>> cir) {
        if (ParityConfig.NATIVE_RAID_SPAWN_POSITION.get()) {
            cir.setReturnValue(Optional.ofNullable(this.vbp$nativeFindRandomSpawnPos(8)));
        }
    }

    /** Native gives up after the sixth failed attempt ({@code attempt > 5}); 1.21.1 after the fourth. */
    @ModifyConstant(method = "tick", constant = @Constant(intValue = 3))
    private int vbp$attempts(int original) {
        return ParityConfig.NATIVE_RAID_SPAWN_POSITION.get() ? 5 : original;
    }

    @WrapOperation(method = "updateRaiders", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/raid/Raid;removeFromRaid(Lnet/minecraft/world/entity/raid/Raider;Z)V"))
    private void vbp$removeLeader(Raid raid, Raider raider, boolean wanderedOutOfRaid, Operation<Void> original) {
        original.call(raid, raider, wanderedOutOfRaid);
        if (ParityConfig.NATIVE_RAID_LEADER_CLEANUP.get() && raider.isPatrolLeader()) {
            this.removeLeader(raider.getWave());
        }
    }

    @ModifyReturnValue(method = "getLeaderBannerInstance", at = @At("RETURN"))
    private static ItemStack vbp$nativeBanner(ItemStack banner) {
        return OminousBanners.on() ? OminousBanners.toNative(banner) : banner;
    }
}
