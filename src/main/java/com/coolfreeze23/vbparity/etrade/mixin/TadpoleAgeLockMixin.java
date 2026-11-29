package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.AgeLockable;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native Tadpole age lock (26.2): its own synced {@code AGE_LOCKED}, saved as {@code AgeLocked} (entity and bucket),
 * no growth or feeding while locked, and the golden dandelion toggle (age reset to 0, 40-tick cooldown).
 */
@Mixin(Tadpole.class)
public abstract class TadpoleAgeLockMixin extends AbstractFish implements AgeLockable {
    @Unique
    private static final EntityDataAccessor<Boolean> VBP$AGE_LOCKED = SynchedEntityData.defineId(Tadpole.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private int vbp$ageLockParticleTimer;

    @Shadow
    private void setAge(int age) {
    }

    protected TadpoleAgeLockMixin(EntityType<? extends AbstractFish> type, Level level) {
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

    /** 1.21.1 Tadpole has no defineSynchedData of its own. */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VBP$AGE_LOCKED, false);
    }

    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/frog/Tadpole;setAge(I)V"))
    private boolean vbp$noGrowthWhileLocked(Tadpole self, int age) {
        return !(AgeLock.on() && this.vbp$isAgeLocked());
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void vbp$ageLockParticles(CallbackInfo ci) {
        this.vbp$ageLockParticleTimer = AgeLock.makeAgeLockedParticle(this.level(), this, this.vbp$ageLockParticleTimer, this.vbp$isAgeLocked());
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveAgeLocked(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("AgeLocked", this.vbp$isAgeLocked());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$loadAgeLocked(CompoundTag tag, CallbackInfo ci) {
        this.vbp$setAgeLocked(tag.getBoolean("AgeLocked"));
    }

    @Inject(method = "saveToBucketTag", at = @At("TAIL"))
    private void vbp$bucketAgeLocked(ItemStack stack, CallbackInfo ci) {
        boolean locked = this.vbp$isAgeLocked();
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putBoolean("AgeLocked", locked));
    }

    @Inject(method = "loadFromBucketTag", at = @At("TAIL"))
    private void vbp$unbucketAgeLocked(CompoundTag tag, CallbackInfo ci) {
        this.vbp$setAgeLocked(tag.getBoolean("AgeLocked"));
    }

    /** Native: {@code if (this.isFood(itemStack) && !this.isAgeLocked())}. */
    @ModifyExpressionValue(method = "mobInteract", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/frog/Tadpole;isFood(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean vbp$noFeedingWhileLocked(boolean isFood) {
        return isFood && !(AgeLock.on() && this.vbp$isAgeLocked());
    }

    /** Native: {@code else if (AgeableMob.canUseGoldenDandelion(itemStack, true, ageLockParticleTimer, this))}, before the bucket. */
    @Inject(method = "mobInteract", cancellable = true, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/Bucketable;bucketMobPickup(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Optional;"))
    private void vbp$goldenDandelion(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (AgeLock.canUseGoldenDandelion(stack, true, this.vbp$ageLockParticleTimer, this)) {
            AgeLock.setAgeLocked(this, this::vbp$isAgeLocked, player, stack, mob -> {
                this.vbp$setAgeLocked(!this.vbp$isAgeLocked());
                this.setAge(0);
                this.vbp$ageLockParticleTimer = AgeLock.AGE_LOCK_COOLDOWN_TICKS;
            });
            cir.setReturnValue(InteractionResult.sidedSuccess(this.level().isClientSide()));
        }
    }
}
