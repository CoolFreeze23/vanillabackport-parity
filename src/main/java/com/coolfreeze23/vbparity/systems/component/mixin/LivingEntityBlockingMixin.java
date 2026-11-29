package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeBlocking;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.BlocksAttacks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native blocking with a {@code blocks_attacks} item, and the native {@code break_sound}. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityBlockingMixin {
    @Inject(method = "isBlocking", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeIsBlocking(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isUsingItem() && NativeBlocking.of(self.getUseItem()) != null) {
            cir.setReturnValue(NativeBlocking.blockingWith(self) != null);
        }
    }

    @Inject(method = "isDamageSourceBlocked", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBlocked(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isUsingItem() && NativeBlocking.of(self.getUseItem()) != null) {
            ItemStack with = NativeBlocking.blockingWith(self);
            BlocksAttacks blocks = with != null ? NativeBlocking.of(with) : null;
            // The amount is not known here; any reduction that applies to a 1-point hit means this source is blocked.
            cir.setReturnValue(blocks != null && NativeBlocking.blockedAmount(self, blocks, source, Float.MAX_VALUE) > 0.0F);
        }
    }

    /** Native {@code breakItem}: the stack's {@code break_sound} replaces the item's breaking sound. */
    @WrapOperation(method = "breakItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getBreakingSound()Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent vbp$breakSound(ItemStack stack, Operation<SoundEvent> original) {
        Holder<SoundEvent> sound = NativeComponents.get(stack, NativeComponents.BREAK_SOUND);
        return sound != null ? sound.value() : original.call(stack);
    }

    /**
     * Native blocking has no shield-block entity event: the blocking item's own {@code block_sound} is played by the
     * server (NativeBlocking), so the 1.21.1 event 29 (always the shield sound, on the client) is not sent for it.
     */
    @com.llamalad7.mixinextras.injector.v2.WrapWithCondition(method = "hurt",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;broadcastEntityEvent(Lnet/minecraft/world/entity/Entity;B)V"))
    private boolean vbp$noShieldEvent(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity, byte event) {
        LivingEntity self = (LivingEntity) (Object) this;
        return event != 29 || !self.isUsingItem() || NativeBlocking.of(self.getUseItem()) == null;
    }
}
