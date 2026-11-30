package com.coolfreeze23.vbparity.animals.water.mixin;

import com.coolfreeze23.vbparity.animals.water.SalmonSize;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * PAS-GW-05: native 26.2 salmon sizes. Small (weight 30, scale 0.5), medium (50, 1.0) and large (15, 1.5), drawn with
 * one {@code this.random.nextInt(95)} before the rest of finalizeSpawn; saved as NBT {@code type}; the hitbox scales with
 * the size. The bucket keeps the size in the native {@code salmon/size} item component (systems component port; the
 * stack's component is applied after finalizeSpawn, as native); with components off it rides in the bucket entity data
 * under the same {@code type} key, which is still read from old buckets. The size is always saved; while the switch is off no size
 * is rolled and every salmon acts (and is shown) as medium.
 */
@Mixin(Salmon.class)
public abstract class SalmonSizeMixin extends AbstractSchoolingFish implements SalmonSize.Holder {
    @Unique
    private static final EntityDataAccessor<Integer> VBP$TYPE = SynchedEntityData.defineId(Salmon.class, EntityDataSerializers.INT);
    @Unique
    private SalmonSize vbp$size = SalmonSize.MEDIUM;

    protected SalmonSizeMixin(EntityType<? extends AbstractSchoolingFish> type, Level level) {
        super(type, level);
    }

    @Override
    public SalmonSize vbp$getSize() {
        if (this.level().isClientSide) {
            return SalmonSize.byId(this.entityData.get(VBP$TYPE));
        }
        return this.vbp$size != null ? this.vbp$size : SalmonSize.MEDIUM;
    }

    @Override
    public void vbp$setSize(SalmonSize size) {
        this.vbp$size = size;
        this.vbp$sync();
    }

    @Override
    public SalmonSize vbp$renderSize() {
        return SalmonSize.byId(this.entityData.get(VBP$TYPE));
    }

    @Unique
    private void vbp$sync() {
        if (!this.level().isClientSide) {
            this.entityData.set(VBP$TYPE, (SalmonSize.on() ? this.vbp$getSize() : SalmonSize.MEDIUM).id());
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VBP$TYPE, SalmonSize.MEDIUM.id());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (VBP$TYPE.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.vbp$sync();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(SalmonSize.TAG, this.vbp$getSize().serializedName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.vbp$setSize(tag.contains(SalmonSize.TAG, Tag.TAG_STRING) ? SalmonSize.byName(tag.getString(SalmonSize.TAG)) : SalmonSize.MEDIUM);
    }

    @Override
    public void saveToBucketTag(ItemStack bucket) {
        super.saveToBucketTag(bucket);
        if (SalmonSize.on() && com.coolfreeze23.vbparity.systems.component.NativeComponents.on()
            && com.coolfreeze23.vbparity.systems.component.NativeComponents.active(
                com.coolfreeze23.vbparity.systems.component.type.VariantComponents.SALMON_SIZE) != null) {
            // Native Salmon.saveToBucketTag: bucket.copyFrom(SALMON_SIZE, this); the size is not in the bucket entity data.
            com.coolfreeze23.vbparity.systems.component.type.VariantComponents.copyTo(bucket, this,
                com.coolfreeze23.vbparity.systems.component.type.VariantComponents.SALMON_SIZE);
            return;
        }
        String name = this.vbp$getSize().serializedName();
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, bucket, tag -> tag.putString(SalmonSize.TAG, name));
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        super.loadFromBucketTag(tag);
        if (tag.contains(SalmonSize.TAG, Tag.TAG_STRING)) {
            this.vbp$setSize(SalmonSize.byName(tag.getString(SalmonSize.TAG)));
        }
    }

    @Override
    @SuppressWarnings({"deprecation", "OverrideOnly"})
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        if (SalmonSize.on()) {
            this.vbp$setSize(SalmonSize.roll(this.random.nextInt(95)));
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        float scale = SalmonSize.on() || this.level().isClientSide ? this.vbp$getSize().scale() : 1.0F;
        return super.getDefaultDimensions(pose).scale(scale);
    }
}
