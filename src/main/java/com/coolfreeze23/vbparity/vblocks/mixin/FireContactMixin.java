package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.InsideEffects;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native BaseFireBlock.entityInside.
 * <ul>
 * <li>VBLK-X01: during a native path walk the block queues CLEAR_FREEZE and FIRE_IGNITE, and the inFire damage after
 * FIRE_IGNITE, in the walk's {@link InsideEffects.Collector}.</li>
 * <li>Trace A-NEW-4 (native_fire_contact), when called outside a walk: the same effects at once: freeze ticks cleared,
 * native fireIgnite (negative ticks count up by one, a server player gains nextInt(1, 3), then igniteForSeconds(8)
 * unless negative), then the damage. 1.21.1 adds 1 and ignites only at exactly 0.</li>
 * </ul>
 */
@Mixin(BaseFireBlock.class)
public abstract class FireContactMixin {
    @Shadow
    @Final
    private float fireDamage;

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeContact(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        InsideEffects.Collector collector = InsideEffects.current();
        if (collector != null) {
            ci.cancel();
            float damage = this.fireDamage;
            collector.apply(InsideEffects.Type.CLEAR_FREEZE);
            collector.apply(InsideEffects.Type.FIRE_IGNITE);
            collector.runAfter(InsideEffects.Type.FIRE_IGNITE, e -> e.hurt(e.level().damageSources().inFire(), damage));
            return;
        }
        if (ParityConfig.NATIVE_FIRE_CONTACT.get()) {
            entity.setTicksFrozen(0);
        }
    }

    @WrapOperation(method = "entityInside", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;fireImmune()Z"))
    private boolean vbp$nativeIgnite(Entity entity, Operation<Boolean> original) {
        boolean immune = original.call(entity);
        if (immune || !ParityConfig.NATIVE_FIRE_CONTACT.get()) {
            return immune;
        }
        InsideEffects.fireIgnite(entity);
        return true; // skip the 1.21.1 ignite block; the damage below still runs
    }
}
