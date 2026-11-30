package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-32 conduit {@code Target}: the native conduit keeps its target as an {@code EntityReference} (26.2
 * {@code ConduitBlockEntity.updateAndAttackTarget / updateDestroyTarget / selectNewTarget}):
 * <ul>
 * <li>a loaded reference is kept until it resolves; a resolved target that is dead or 8+ blocks away is dropped before
 * the attack (1.21.1 attacked whatever entity with that UUID it found in the box, once, without those checks);</li>
 * <li>the reference resolves by UUID in any dimension, and is saved (and sent to clients) even while unresolved
 * (1.21.1 saved only a resolved target, so an unloaded target was forgotten on save);</li>
 * <li>a new target is drawn only when there is no reference; the block update is sent when the reference changes.</li>
 * </ul>
 */
@Mixin(ConduitBlockEntity.class)
public abstract class ConduitTargetMixin {
    @Shadow
    @Nullable
    private LivingEntity destroyTarget;
    @Shadow
    @Nullable
    private UUID destroyTargetUUID;

    @Unique
    private static boolean vbp$on() {
        return ParityConfig.on(ParityConfig.NATIVE_CONDUIT_TARGET);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void vbp$loadReference(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        Level level = ((ConduitBlockEntity) (Object) this).getLevel();
        if (vbp$on() && (level == null || !level.isClientSide)) {
            this.destroyTarget = null;
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void vbp$saveReference(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (vbp$on() && this.destroyTarget == null && this.destroyTargetUUID != null) {
            tag.putUUID("Target", this.destroyTargetUUID);
        }
    }

    @Inject(method = "updateDestroyTarget", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeTarget(Level level, BlockPos pos, BlockState state, List<BlockPos> positions, ConduitBlockEntity be, CallbackInfo ci) {
        if (!vbp$on() || !(level instanceof ServerLevel server)) {
            return;
        }
        ci.cancel();
        ConduitTargetMixin self = (ConduitTargetMixin) (Object) be;
        UUID oldRef = self.destroyTarget != null ? self.destroyTarget.getUUID() : self.destroyTargetUUID;
        UUID newRef;
        if (positions.size() < 42) {
            newRef = null;
        } else if (oldRef == null) {
            List<LivingEntity> candidates = server.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(8.0),
                e -> e instanceof Enemy && e.isInWaterOrRain());
            newRef = candidates.isEmpty() ? null : candidates.get(server.getRandom().nextInt(candidates.size())).getUUID();
        } else {
            LivingEntity current = vbp$resolve(server, self, oldRef);
            newRef = current != null && current.isAlive() && pos.closerThan(current.blockPosition(), 8.0) ? oldRef : null;
        }
        LivingEntity target = newRef == null ? null : vbp$resolve(server, self, newRef);
        if (target != null) {
            server.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.CONDUIT_ATTACK_TARGET, SoundSource.BLOCKS, 1.0F, 1.0F);
            target.hurt(server.damageSources().magic(), 4.0F);
        }
        self.destroyTarget = target;
        self.destroyTargetUUID = target == null ? newRef : null;
        if (!Objects.equals(newRef, oldRef)) {
            server.sendBlockUpdated(pos, state, state, 2);
        }
    }

    /** Native EntityReference.getEntity: the held entity while it is not removed, else a lookup in every dimension. */
    @Unique
    @Nullable
    private static LivingEntity vbp$resolve(ServerLevel level, ConduitTargetMixin self, UUID uuid) {
        if (self.destroyTarget != null && !self.destroyTarget.isRemoved() && self.destroyTarget.getUUID().equals(uuid)) {
            return self.destroyTarget;
        }
        Entity found = level.getEntity(uuid);
        if (found == null) {
            for (ServerLevel other : level.getServer().getAllLevels()) {
                if (other != level && (found = other.getEntity(uuid)) != null) {
                    break;
                }
            }
        }
        return found instanceof LivingEntity living && !living.isRemoved() ? living : null;
    }
}
