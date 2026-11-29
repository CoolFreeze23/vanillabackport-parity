package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.AgeLockable;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AI-SLF-D3 / AI-VAR-D2: the native age lock on {@code AgeableMob} (26.2): synced {@code AGE_LOCKED}, saved as
 * {@code AgeLocked}, the golden dandelion toggle in {@code mobInteract} (40-tick cooldown, age reset to the baby start
 * age, persistence, use/unuse sound, pause/reset particles) and {@code aiStep} growing only while {@code canAgeUp()}.
 */
@Mixin(AgeableMob.class)
public abstract class AgeableMobAgeLockMixin extends PathfinderMob implements AgeLockable {
    @Unique
    private static final EntityDataAccessor<Boolean> VBP$AGE_LOCKED = SynchedEntityData.defineId(AgeableMob.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private int vbp$ageLockParticleTimer;

    protected AgeableMobAgeLockMixin(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean vbp$isAgeLocked() {
        return this.entityData.get(VBP$AGE_LOCKED);
    }

    @Override
    public void vbp$setAgeLocked(boolean locked) {
        this.entityData.set(VBP$AGE_LOCKED, locked);
    }

    @Override
    public int vbp$ageLockParticleTimer() {
        return this.vbp$ageLockParticleTimer;
    }

    @Override
    public void vbp$setAgeLockParticleTimer(int ticks) {
        this.vbp$ageLockParticleTimer = ticks;
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void vbp$defineAgeLocked(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(VBP$AGE_LOCKED, false);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveAgeLocked(CompoundTag tag, CallbackInfo ci) {
        if (AgeLock.canBeABaby((AgeableMob) (Object) this)) {
            tag.putBoolean("AgeLocked", this.vbp$isAgeLocked());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$loadAgeLocked(CompoundTag tag, CallbackInfo ci) {
        if (AgeLock.canBeABaby((AgeableMob) (Object) this)) {
            this.vbp$setAgeLocked(tag.getBoolean("AgeLocked"));
        }
    }

    /** Native aiStep: {@code if (canAgeUp()) setAge(++age)}; a locked baby (or a skeleton/zombie horse foal) stays put. */
    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/AgeableMob;setAge(I)V", ordinal = 0))
    private boolean vbp$growOnlyWhenCanAgeUp(AgeableMob self, int age) {
        // MAYHEM-25: a zombie horse foal never grows (VB content, whatever golden_dandelion says); the one canAgeUp hook.
        // PAS-BE-16: a skeleton horse foal never grows natively either (native_skeleton_horse).
        if (self instanceof net.minecraft.world.entity.animal.horse.ZombieHorse
            || self instanceof net.minecraft.world.entity.animal.horse.SkeletonHorse && com.coolfreeze23.vbparity.shared.ParityConfig.NATIVE_SKELETON_HORSE.get()) {
            return false;
        }
        return !AgeLock.on() || AgeLock.canAgeUp(self);
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void vbp$ageLockParticles(CallbackInfo ci) {
        this.vbp$ageLockParticleTimer = AgeLock.makeAgeLockedParticle(this.level(), this, this.vbp$ageLockParticleTimer, this.vbp$isAgeLocked());
    }

    /** Native {@code AgeableMob.mobInteract} (1.21.1 AgeableMob has none, so this is the first stop above Mob). */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack itemInHand = player.getItemInHand(hand);
        AgeableMob self = (AgeableMob) (Object) this;
        if (AgeLock.canUseGoldenDandelion(itemInHand, self.isBaby(), this.vbp$ageLockParticleTimer, this)) {
            AgeLock.setAgeLocked(this, this::vbp$isAgeLocked, player, itemInHand, mob -> {
                this.vbp$setAgeLocked(!this.vbp$isAgeLocked());
                self.setAge(AgeLock.babyStartAge(self));
                this.vbp$ageLockParticleTimer = AgeLock.AGE_LOCK_COOLDOWN_TICKS;
            });
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }
}
