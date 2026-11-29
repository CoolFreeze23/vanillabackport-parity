package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.GiftLoot;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-GW-01: the grown-up scute drops from gameplay/turtle_grow at Y+0.
 * PAS-GW-13: a turtle loaded without a saved home gets its own position as home, not 0,0,0.
 */
@Mixin(Turtle.class)
public abstract class TurtleNativeMixin {
    @WrapOperation(
        method = "ageBoundaryReached",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Turtle;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;I)Lnet/minecraft/world/entity/item/ItemEntity;")
    )
    private ItemEntity vbp$growLoot(Turtle self, ItemLike item, int offset, Operation<ItemEntity> original) {
        if (!ParityConfig.NATIVE_GIFT_LOOT.get()) {
            return original.call(self, item, offset);
        }
        if (self.level() instanceof ServerLevel level) {
            GiftLoot.drop(level, self, GiftLoot.TURTLE_GROW, stack -> self.spawnAtLocation(stack, 0.0F));
        }
        return null;
    }

    @WrapOperation(method = "readAdditionalSaveData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Turtle;setHomePos(Lnet/minecraft/core/BlockPos;)V"))
    private void vbp$homeFallback(Turtle self, BlockPos pos, Operation<Void> original, @Local(argsOnly = true) CompoundTag tag) {
        if (ParityConfig.NATIVE_MOB_DATA.get() && !tag.contains("HomePosX")) {
            pos = self.blockPosition();
        }
        original.call(self, pos);
    }
}
