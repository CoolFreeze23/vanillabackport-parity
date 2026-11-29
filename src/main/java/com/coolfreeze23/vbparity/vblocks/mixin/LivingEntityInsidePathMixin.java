package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-X01: native LivingEntity.aiStep applies the tick's inside-block effects right after travel (on the server, or
 * for the entity the client controls). Native moved two 1.21.1 LivingEntity steps into those effects: the water /
 * powder-snow extinguish in baseTick (now water EXTINGUISH, rain in applyEffectsFromBlocks) and the powder-snow +1
 * freeze tick in aiStep (now FREEZE); both are skipped here.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityInsidePathMixin {
    @Inject(method = "aiStep", at = @At(value = "INVOKE_STRING",
        target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", args = "ldc=freezing"))
    private void vbp$applyAfterTravel(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (InsidePathEntity.on() && (!self.level().isClientSide || self.isControlledByLocalInstance())) {
            ((InsidePathEntity) self).vbp$applyEffectsFromBlocks();
        }
    }

    @WrapWithCondition(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;extinguishFire()V"))
    private boolean vbp$noBaseTickExtinguish(LivingEntity self) {
        return !InsidePathEntity.on();
    }

    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setTicksFrozen(I)V", ordinal = 0))
    private boolean vbp$noPowderSnowFreezeHere(LivingEntity self, int ticks) {
        return !InsidePathEntity.on();
    }
}
