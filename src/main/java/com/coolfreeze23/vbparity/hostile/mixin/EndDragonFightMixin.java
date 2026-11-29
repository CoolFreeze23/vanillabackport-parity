package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.DragonFightAccess;
import com.coolfreeze23.vbparity.hostile.DragonRespawnData;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.common.collect.ContiguousSet;
import com.google.common.collect.DiscreteDomain;
import com.google.common.collect.Range;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.end.DragonRespawnAnimation;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The End dragon fight as in the current game ({@code EnderDragonFight}):
 * <ul>
 * <li>HOS-B07: the fight also waits for the entities of the 3x3 chunks around the origin ({@code isArenaLoaded}) and
 * does nothing at all until the arena is loaded.</li>
 * <li>HOS-B08: a respawn in progress is saved ({@link DragonRespawnData}); its crystals are looked up by UUID every
 * tick, and the sequence is aborted (exit portal back, beams off) once none of them is left.</li>
 * <li>HOS-B09: respawn crystals are searched 3 blocks from the portal centre.</li>
 * <li>HOS-B11: a newly placed exit portal stops its bedrock search at y 63 and stays above the world bottom.</li>
 * <li>HOS-B12: the gateway list is refilled in the same seeded order when it was saved empty.</li>
 * </ul>
 */
@Mixin(EndDragonFight.class)
public abstract class EndDragonFightMixin implements DragonFightAccess {
    @Shadow
    @Final
    private ServerLevel level;
    @Shadow
    @Final
    private BlockPos origin;
    @Shadow
    @Final
    private ObjectArrayList<Integer> gateways;
    @Shadow
    private boolean skipArenaLoadedCheck;
    @Shadow
    @Nullable
    private BlockPos portalLocation;
    @Shadow
    @Nullable
    private DragonRespawnAnimation respawnStage;
    @Shadow
    private int respawnTime;
    @Shadow
    @Nullable
    private List<EndCrystal> respawnCrystals;

    @Unique
    private List<UUID> vbp$crystalIds = List.of();
    @Unique
    private boolean vbp$newPortalLocation;

    @Shadow
    private boolean isArenaLoaded() {
        throw new AssertionError();
    }

    @Shadow
    private void spawnExitPortal(boolean active) {
        throw new AssertionError();
    }

    @Shadow
    public abstract void resetSpikeCrystals();

    @Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;JLnet/minecraft/world/level/dimension/end/EndDragonFight$Data;Lnet/minecraft/core/BlockPos;)V",
        at = @At("TAIL"))
    private void vbp$init(ServerLevel level, long seed, EndDragonFight.Data data, BlockPos origin, CallbackInfo ci) {
        if (this.gateways.isEmpty() && ParityConfig.on(ParityConfig.NATIVE_GATEWAY_REFILL)) {
            ObjectArrayList<Integer> newGateways = new ObjectArrayList<>(ContiguousSet.create(Range.closedOpen(0, 20), DiscreteDomain.integers()));
            Util.shuffle(newGateways, RandomSource.create(seed));
            this.gateways.addAll(newGateways);
        }
        DragonRespawnData.attach(level, (EndDragonFight) (Object) this);
    }

    // ---------------------------------------------------------------- HOS-B07

    @Unique
    private boolean vbp$arenaEntitiesLoaded() {
        ChunkPos chunkOrigin = new ChunkPos(this.origin);
        return ChunkPos.rangeClosed(chunkOrigin, 1).allMatch(pos -> this.level.areEntitiesLoaded(pos.toLong()));
    }

    @ModifyReturnValue(method = "isArenaLoaded", at = @At("RETURN"))
    private boolean vbp$entitiesLoaded(boolean loaded) {
        if (loaded && !this.skipArenaLoadedCheck && ParityConfig.NATIVE_DRAGON_FIGHT_LOAD_CHECK.get()) {
            return this.vbp$arenaEntitiesLoaded();
        }
        return loaded;
    }

    @Inject(method = "tick", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/server/level/ServerChunkCache;addRegionTicket(Lnet/minecraft/server/level/TicketType;Lnet/minecraft/world/level/ChunkPos;ILjava/lang/Object;)V"))
    private void vbp$waitForArena(CallbackInfo ci) {
        if (ParityConfig.NATIVE_DRAGON_FIGHT_LOAD_CHECK.get() && !this.isArenaLoaded()) {
            ci.cancel();
        }
    }

    // ---------------------------------------------------------------- HOS-B08

    @Inject(method = "respawnDragon", at = @At("TAIL"))
    private void vbp$rememberCrystals(List<EndCrystal> crystals, CallbackInfo ci) {
        if (this.respawnStage != null && this.respawnCrystals != null) {
            List<UUID> ids = new ArrayList<>();
            for (EndCrystal crystal : this.respawnCrystals) {
                ids.add(crystal.getUUID());
            }
            this.vbp$crystalIds = ids;
        }
    }

    @Inject(method = "tick", cancellable = true, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/dimension/end/DragonRespawnAnimation;tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/dimension/end/EndDragonFight;Ljava/util/List;ILnet/minecraft/core/BlockPos;)V"))
    private void vbp$resolveCrystals(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE.get() || this.respawnCrystals == null) {
            return;
        }
        if (!this.skipArenaLoadedCheck && !this.vbp$arenaEntitiesLoaded()) {
            ci.cancel();
            return;
        }
        List<EndCrystal> resolved = new ArrayList<>();
        for (UUID id : this.vbp$crystalIds) {
            Entity entity = this.level.getEntity(id);
            if (entity instanceof EndCrystal crystal) {
                resolved.add(crystal);
            }
        }
        // the list object is already on the stack for the stage's tick, so it is refilled in place
        this.respawnCrystals.clear();
        this.respawnCrystals.addAll(resolved);
        if (resolved.isEmpty()) {
            this.respawnStage = null;
            this.respawnTime = 0;
            this.resetSpikeCrystals();
            this.spawnExitPortal(true);
            ci.cancel();
        }
    }

    @Override
    public DragonRespawnAnimation vbp$respawnStage() {
        return this.respawnStage;
    }

    @Override
    public int vbp$respawnTime() {
        return this.respawnTime;
    }

    @Override
    public List<UUID> vbp$respawnCrystalIds() {
        return this.vbp$crystalIds;
    }

    @Override
    public void vbp$restoreRespawn(DragonRespawnAnimation stage, int time, List<UUID> crystalIds) {
        this.respawnStage = stage;
        this.respawnTime = time;
        this.vbp$crystalIds = List.copyOf(crystalIds);
        this.respawnCrystals = new ArrayList<>();
    }

    // ---------------------------------------------------------------- HOS-B09

    @ModifyArg(method = "tryRespawn", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;I)Lnet/minecraft/core/BlockPos;"))
    private int vbp$crystalRadius(int distance) {
        return ParityConfig.NATIVE_RESPAWN_CRYSTAL_RADIUS.get() ? 3 : distance;
    }

    // ---------------------------------------------------------------- HOS-B11

    @Inject(method = "spawnExitPortal", at = @At("HEAD"))
    private void vbp$portalLocationNew(boolean active, CallbackInfo ci) {
        this.vbp$newPortalLocation = this.portalLocation == null;
    }

    @ModifyExpressionValue(method = "spawnExitPortal", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getSeaLevel()I"))
    private int vbp$bedrockSearchFloor(int seaLevel) {
        return ParityConfig.NATIVE_EXIT_PORTAL_PLACEMENT.get() ? 63 : seaLevel;
    }

    @ModifyArg(method = "spawnExitPortal", index = 4, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/feature/EndPodiumFeature;place(Lnet/minecraft/world/level/levelgen/feature/configurations/FeatureConfiguration;Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z"))
    private BlockPos vbp$aboveWorldBottom(BlockPos pos) {
        if (this.vbp$newPortalLocation && pos != null && ParityConfig.NATIVE_EXIT_PORTAL_PLACEMENT.get()) {
            this.portalLocation = pos.atY(Math.max(this.level.getMinBuildHeight() + 1, pos.getY()));
            return this.portalLocation;
        }
        return pos;
    }
}
