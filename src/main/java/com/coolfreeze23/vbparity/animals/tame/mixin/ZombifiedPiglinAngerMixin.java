package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.animals.tame.NativeAnger;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-TN-01 / PAS-TN-11: native NeutralMob anger for the ZombifiedPiglin (see {@link NativeAnger}). */
@Mixin(ZombifiedPiglin.class)
public abstract class ZombifiedPiglinAngerMixin extends Mob {
    @Unique
    private long vbp$angerEnd = -1L;

    protected ZombifiedPiglinAngerMixin(EntityType<? extends Mob> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/ZombifiedPiglin;updatePersistentAnger(Lnet/minecraft/server/level/ServerLevel;Z)V"))
    private void vbp$nativeUpdate(ZombifiedPiglin self, ServerLevel level, boolean stay, Operation<Void> original) {
        if (NativeAnger.on()) {
            NativeAnger.update(this, level, stay);
        } else {
            original.call(self, level, stay);
        }
    }

    @Inject(method = "getRemainingPersistentAngerTime", at = @At("HEAD"), cancellable = true)
    private void vbp$deadline(CallbackInfoReturnable<Integer> cir) {
        if (NativeAnger.on() && !this.level().isClientSide) {
            long remaining = this.vbp$angerEnd < 0L ? 0L : this.vbp$angerEnd - this.level().getGameTime();
            cir.setReturnValue((int) Math.max(0L, Math.min(Integer.MAX_VALUE, remaining)));
        }
    }

    @Inject(method = "setRemainingPersistentAngerTime", at = @At("HEAD"))
    private void vbp$setDeadline(int time, CallbackInfo ci) {
        if (!this.level().isClientSide) {
            this.vbp$angerEnd = time > 0 ? this.level().getGameTime() + time : -1L;
        }
    }

    @WrapOperation(method = "addAdditionalSaveData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/ZombifiedPiglin;addPersistentAngerSaveData(Lnet/minecraft/nbt/CompoundTag;)V"))
    private void vbp$save(ZombifiedPiglin self, CompoundTag tag, Operation<Void> original) {
        original.call(self, tag);
        NativeAnger.save(this, tag);
    }

    @WrapOperation(method = "readAdditionalSaveData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/ZombifiedPiglin;readPersistentAngerSaveData(Lnet/minecraft/world/level/Level;Lnet/minecraft/nbt/CompoundTag;)V"))
    private void vbp$read(ZombifiedPiglin self, Level level, CompoundTag tag, Operation<Void> original) {
        if (!NativeAnger.read(this, level, tag)) {
            original.call(self, level, tag);
            NativeAnger.readNativeKeysOnly(this, level, tag);
        }
    }

    /** Native isAngryAt only counts a player that is a valid target (not creative, spectator or on Peaceful). */
    public boolean isAngryAt(LivingEntity target) {
        return NativeAnger.isAngryAt(this, target);
    }
}
