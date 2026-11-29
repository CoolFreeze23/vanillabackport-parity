package com.coolfreeze23.vbparity.animals.water.mixin;

import com.coolfreeze23.vbparity.animals.water.BucketRelease;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PAS-GW-15: native MobBucketItem.spawn creates the mob, loads the bucket data, adds it to the level and only then plays
 * its ambient sound (so a {@code Silent} bucketed mob stays silent).
 */
@Mixin(MobBucketItem.class)
public abstract class MobBucketItemMixin {
    @Shadow
    @Final
    private EntityType<?> type;

    @Inject(method = "spawn", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeOrder(ServerLevel level, ItemStack stack, BlockPos pos, CallbackInfo ci) {
        if (!ParityConfig.nativeBucketRelease()) {
            return;
        }
        ci.cancel();
        Object created;
        BucketRelease.RELEASING.set(true);
        try {
            created = vbp$create(this.type, level, stack, pos);
        } finally {
            BucketRelease.RELEASING.set(false);
        }
        if (created instanceof Bucketable bucketable) {
            CustomData data = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
            bucketable.loadFromBucketTag(data.copyTag());
            bucketable.setFromBucket(true);
        }
        if (created instanceof Mob mob) {
            level.addFreshEntityWithPassengers(mob);
            mob.playAmbientSound();
        } else if (created instanceof Entity entity) {
            level.addFreshEntityWithPassengers(entity);
        }
    }

    @Unique
    private static <T extends Entity> T vbp$create(EntityType<T> type, ServerLevel level, ItemStack stack, BlockPos pos) {
        return type.create(level, EntityType.<T>createDefaultStackConfig(level, stack, null), pos, MobSpawnType.BUCKET, true, false);
    }
}
