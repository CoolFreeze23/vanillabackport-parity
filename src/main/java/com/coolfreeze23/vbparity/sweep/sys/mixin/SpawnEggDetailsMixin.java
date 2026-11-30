package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.sweep.sys.ItemSpawnComponents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-UI14 spawn-egg details (26.2 {@code SpawnEggItem}):
 * <ul>
 * <li>{@code useOn}: the {@code entity_place} game event is at the spawn position (the clicked block, or the block next
 * to it when the clicked one has a collision shape); 1.21.1 used the clicked block.</li>
 * <li>{@code use} (on a liquid): the event is at the clicked liquid block's centre; 1.21.1 used the mob's position.</li>
 * <li>{@code spawnOffspringFromSpawnEgg}: the baby takes the egg's components (variants, custom name, custom data)
 * before it is added; 1.21.1 only set the name, after adding it.</li>
 * </ul>
 */
@Mixin(SpawnEggItem.class)
public abstract class SpawnEggDetailsMixin {
    @WrapOperation(method = "useOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;gameEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/core/BlockPos;)V",
        ordinal = 1))
    private void vbp$placeEventAtSpawn(Level level, Entity user, Holder<GameEvent> event, BlockPos clicked, Operation<Void> original,
                                       @Local(ordinal = 1) BlockPos spawnPos) {
        original.call(level, user, event, ItemSpawnComponents.on() ? spawnPos : clicked);
    }

    @WrapOperation(method = "use", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;gameEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;)V"))
    private void vbp$placeEventAtLiquid(Level level, Entity user, Holder<GameEvent> event, Vec3 at, Operation<Void> original,
                                        @Local BlockPos clicked) {
        original.call(level, user, event, ItemSpawnComponents.on() ? Vec3.atCenterOf(clicked) : at);
    }

    @WrapOperation(method = "spawnOffspringFromSpawnEgg", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void vbp$componentsBeforeAdd(ServerLevel level, Entity baby, Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
        if (ItemSpawnComponents.on()) {
            ItemSpawnComponents.applyAll(baby, stack);
        }
        original.call(level, baby);
    }
}
