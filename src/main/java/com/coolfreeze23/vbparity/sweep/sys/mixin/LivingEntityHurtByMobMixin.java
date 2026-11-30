package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-32 {@code last_hurt_by_mob}: the native LivingEntity keeps its attacker as an {@code EntityReference} (26.2
 * {@code LivingEntity.lastHurtByMob}): a UUID that resolves to the entity (in any dimension) while it is loaded and not
 * removed, and that is saved as {@code last_hurt_by_mob} with {@code ticks_since_last_hurt_by_mob}. 1.21.1 holds the
 * entity object, drops it when the attacker is removed for any reason (including chunk unload), and never saves it.
 * <p>
 * Port: the 1.21.1 field holds the resolved entity, {@code vbp$hurtByMobUuid} the reference while unresolved. Every read
 * in {@code baseTick}, {@code getLastHurtByMob} and {@code getKillCredit} goes through the native resolution, so the
 * 100-tick forget and the dead-attacker clear only run on a resolved attacker, as natively.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityHurtByMobMixin {
    @Shadow
    @Nullable
    private LivingEntity lastHurtByMob;
    @Shadow
    private int lastHurtByMobTimestamp;

    @Unique
    @Nullable
    private UUID vbp$hurtByMobUuid;

    @Unique
    private static boolean vbp$on() {
        return ParityConfig.on(ParityConfig.NATIVE_HURT_BY_MOB_MEMORY);
    }

    /** Native EntityReference.getEntity(level, LivingEntity.class). */
    @Unique
    @Nullable
    private LivingEntity vbp$resolve() {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!vbp$on() || !(self.level() instanceof ServerLevel level)) {
            return this.lastHurtByMob;
        }
        if (this.lastHurtByMob != null) {
            if (!this.lastHurtByMob.isRemoved()) {
                return this.lastHurtByMob;
            }
            this.vbp$hurtByMobUuid = this.lastHurtByMob.getUUID();
            this.lastHurtByMob = null;
        }
        if (this.vbp$hurtByMobUuid != null) {
            Entity found = level.getEntity(this.vbp$hurtByMobUuid);
            if (found == null) {
                for (ServerLevel other : level.getServer().getAllLevels()) {
                    if (other != level) {
                        found = other.getEntity(this.vbp$hurtByMobUuid);
                        if (found != null) {
                            break;
                        }
                    }
                }
            }
            if (found instanceof LivingEntity living && !living.isRemoved()) {
                this.lastHurtByMob = living;
                this.vbp$hurtByMobUuid = null;
                return living;
            }
        }
        return null;
    }

    @WrapOperation(method = {"baseTick", "getLastHurtByMob", "getKillCredit"}, at = @At(value = "FIELD",
        target = "Lnet/minecraft/world/entity/LivingEntity;lastHurtByMob:Lnet/minecraft/world/entity/LivingEntity;",
        opcode = org.objectweb.asm.Opcodes.GETFIELD))
    private LivingEntity vbp$readReference(LivingEntity self, Operation<LivingEntity> original) {
        return vbp$on() ? vbp$resolve() : original.call(self);
    }

    @Inject(method = "setLastHurtByMob", at = @At("HEAD"))
    private void vbp$setClearsReference(LivingEntity mob, CallbackInfo ci) {
        this.vbp$hurtByMobUuid = null;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveReference(CompoundTag tag, CallbackInfo ci) {
        if (!vbp$on()) {
            return;
        }
        UUID uuid = this.lastHurtByMob != null ? this.lastHurtByMob.getUUID() : this.vbp$hurtByMobUuid;
        if (uuid != null) {
            tag.putUUID("last_hurt_by_mob", uuid);
            tag.putInt("ticks_since_last_hurt_by_mob", ((LivingEntity) (Object) this).tickCount - this.lastHurtByMobTimestamp);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$loadReference(CompoundTag tag, CallbackInfo ci) {
        if (vbp$on() && tag.hasUUID("last_hurt_by_mob")) {
            this.lastHurtByMob = null;
            this.vbp$hurtByMobUuid = tag.getUUID("last_hurt_by_mob");
            this.lastHurtByMobTimestamp = ((LivingEntity) (Object) this).tickCount - tag.getInt("ticks_since_last_hurt_by_mob");
        }
    }
}
