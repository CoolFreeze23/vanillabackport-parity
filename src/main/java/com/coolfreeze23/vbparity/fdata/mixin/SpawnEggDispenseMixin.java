package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-SERVER-12. Native SpawnEggItemBehavior: when nothing spawns (a monster on Peaceful, a type that cannot be created)
 * the egg is kept and no ENTITY_PLACE event is sent.
 */
@Mixin(targets = "net.minecraft.core.dispenser.DispenseItemBehavior$1")
public abstract class SpawnEggDispenseMixin {
    @WrapOperation(
        method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityType;spawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/MobSpawnType;ZZ)Lnet/minecraft/world/entity/Entity;")
    )
    private Entity vbp$recordSpawn(EntityType<?> type, ServerLevel level, ItemStack stack, Player player, BlockPos pos, MobSpawnType reason,
                                   boolean offset, boolean flag, Operation<Entity> original, @Share("vbpNothing") LocalBooleanRef nothing) {
        Entity spawned = original.call(type, level, stack, player, pos, reason, offset, flag);
        nothing.set(spawned == null);
        return spawned;
    }

    @Inject(
        method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"),
        cancellable = true
    )
    private void vbp$keepEgg(BlockSource source, ItemStack stack, CallbackInfoReturnable<ItemStack> cir, @Share("vbpNothing") LocalBooleanRef nothing) {
        if (nothing.get() && ParityConfig.on(ParityConfig.NATIVE_SPAWN_EGG_DISPENSE)) {
            cir.setReturnValue(stack);
        }
    }
}
