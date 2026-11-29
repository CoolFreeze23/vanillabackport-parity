package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-HX02 / VP-HX03: the current game's player kill credit ({@code resolvePlayerResponsibleForDamage}).
 * <ul>
 *   <li>Only a tamed wolf credits its owner (by UUID, so an owner who is not loaded right now is resolved when the mob
 *   dies); a tamed wolf without an owner clears the credit. Cats, parrots and VanillaBackport's tamed nautilus give no
 *   credit (1.21.1 credited every tamed TamableAnimal, with a null player when the owner was not loaded).</li>
 *   <li>The credit is saved as {@code last_hurt_by_player} (UUID) and {@code last_hurt_by_player_memory_time}, so it
 *   survives a chunk unload or restart.</li>
 * </ul>
 * Zombified piglins' own credit rule (HOS-Z01) is not changed here.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityKillCreditMixin extends Entity {
    @Shadow
    @Nullable
    protected Player lastHurtByPlayer;
    @Shadow
    protected int lastHurtByPlayerTime;

    @Unique
    @Nullable
    private UUID vbp$lastHurtByPlayerUuid;

    protected LivingEntityKillCreditMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/TamableAnimal;isTame()Z"))
    private boolean vbp$wolfOnlyCredit(TamableAnimal tamable, Operation<Boolean> original) {
        if (!ParityConfig.NATIVE_KILL_CREDIT.get()) {
            return original.call(tamable);
        }
        if (tamable instanceof Wolf && original.call(tamable)) {
            UUID owner = tamable.getOwnerUUID();
            if (owner != null) {
                this.lastHurtByPlayerTime = 100;
                this.lastHurtByPlayer = this.level().getPlayerByUUID(owner);
                this.vbp$lastHurtByPlayerUuid = owner;
            } else {
                this.lastHurtByPlayer = null;
                this.lastHurtByPlayerTime = 0;
                this.vbp$lastHurtByPlayerUuid = null;
            }
        }
        return false;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void vbp$syncCredit(CallbackInfo ci) {
        this.vbp$sync();
    }

    @Unique
    private void vbp$sync() {
        if (this.lastHurtByPlayer != null) {
            this.vbp$lastHurtByPlayerUuid = this.lastHurtByPlayer.getUUID();
        } else if (this.lastHurtByPlayerTime <= 0) {
            this.vbp$lastHurtByPlayerUuid = null;
        }
    }

    /** An owner (or attacker) known only by UUID is looked up when the mob dies. */
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void vbp$resolveCredit(ServerLevel level, DamageSource source, CallbackInfo ci) {
        if (ParityConfig.NATIVE_KILL_CREDIT.get() && this.lastHurtByPlayer == null && this.lastHurtByPlayerTime > 0 && this.vbp$lastHurtByPlayerUuid != null) {
            this.lastHurtByPlayer = level.getPlayerByUUID(this.vbp$lastHurtByPlayerUuid);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveCredit(CompoundTag tag, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_KILL_CREDIT.get()) {
            return;
        }
        this.vbp$sync();
        if (this.vbp$lastHurtByPlayerUuid != null) {
            tag.putUUID("last_hurt_by_player", this.vbp$lastHurtByPlayerUuid);
            tag.putInt("last_hurt_by_player_memory_time", this.lastHurtByPlayerTime);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readCredit(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_KILL_CREDIT.get() && tag.hasUUID("last_hurt_by_player")) {
            this.vbp$lastHurtByPlayerUuid = tag.getUUID("last_hurt_by_player");
            this.lastHurtByPlayerTime = tag.getInt("last_hurt_by_player_memory_time");
            if (this.level() != null) {
                this.lastHurtByPlayer = this.level().getPlayerByUUID(this.vbp$lastHurtByPlayerUuid);
            }
        }
    }
}
