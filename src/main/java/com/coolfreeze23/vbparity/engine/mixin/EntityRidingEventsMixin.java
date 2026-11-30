package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.NativeRiding;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-D01 (Entity base class, kept to the event calls): native emits ENTITY_MOUNT and START_RIDING only when
 * {@code sendEventAndTriggers} is true, and ENTITY_DISMOUNT only when the passenger is not removed, or is removed for good
 * (not unloaded or changing dimension). Passengers re-attached after a dimension change mount silently.
 */
@Mixin(Entity.class)
public abstract class EntityRidingEventsMixin {
    @WrapWithCondition(method = "addPassenger", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean vbp$silentMount(Entity vehicle, Holder<GameEvent> event, Entity passenger) {
        return !NativeRiding.isSilent();
    }

    @WrapWithCondition(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;forEach(Ljava/util/function/Consumer;)V"))
    private boolean vbp$silentTrigger(Stream<?> stream, Consumer<?> action) {
        return !NativeRiding.isSilent();
    }

    @WrapWithCondition(method = "removePassenger", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean vbp$silentDismount(Entity vehicle, Holder<GameEvent> event, Entity passenger) {
        Entity.RemovalReason reason = passenger.getRemovalReason();
        return !NativeRiding.on() || reason == null || reason.shouldDestroy();
    }

    @WrapOperation(method = "changeDimension", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean vbp$silentDimensionRemount(Entity passenger, Entity vehicle, boolean force, Operation<Boolean> original) {
        return NativeRiding.silently(() -> original.call(passenger, vehicle, force));
    }
}
