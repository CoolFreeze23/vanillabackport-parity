package com.coolfreeze23.vbparity.rentity.mixin.mount;

import com.coolfreeze23.vbparity.rentity.MountEvents;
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
 * RES-ENT-E03: a silent mount (MountEvents) emits no entity_mount game event and no started_riding trigger, and the
 * riders put back after changeDimension mount silently, as native teleportCrossDimension does.
 */
@Mixin(Entity.class)
public abstract class EntityMountEventsMixin {
    @WrapWithCondition(method = "addPassenger", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean vbp$mountEvent(Entity self, Holder<GameEvent> event, Entity passenger) {
        return !MountEvents.silent();
    }

    @WrapWithCondition(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At(value = "INVOKE",
        target = "Ljava/util/stream/Stream;forEach(Ljava/util/function/Consumer;)V"))
    private boolean vbp$startedRidingTrigger(Stream<?> stream, Consumer<?> action) {
        return !MountEvents.silent();
    }

    @WrapOperation(method = "changeDimension", at = @At(value = "INVOKE", target = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean vbp$silentRemount(Entity passenger, Entity vehicle, boolean force, Operation<Boolean> original) {
        return MountEvents.silently(() -> original.call(passenger, vehicle, force));
    }
}
