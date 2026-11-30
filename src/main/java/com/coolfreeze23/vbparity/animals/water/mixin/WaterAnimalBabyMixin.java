package com.coolfreeze23.vbparity.animals.water.mixin;

import com.coolfreeze23.vbparity.animals.water.WaterBaby;
import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.AgeLockable;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * PAS-GW-04: native 26.2 squid, glow squid and dolphins are {@code AgeableWaterCreature}s. 1.21.1 has no such class, so
 * the age state of native {@code AgeableMob} is added here for {@link WaterBaby#canBeABaby} mobs: synced baby flag and
 * {@code AGE_LOCKED}, {@code Age}/{@code ForcedAge}/{@code AgeLocked} NBT (always saved, so the data survives the switch
 * being off), aging in {@code aiStep}, the group baby roll in {@code finalizeSpawn}, {@code ageUp}, and the golden
 * dandelion lock of {@code AgeableMob.mobInteract}. While {@code native_water_creature_babies} is off nothing is a baby.
 * PAS-GW-16 (a): water-animal XP draws from the mob's own random, as native {@code WaterAnimal}.
 */
@Mixin(WaterAnimal.class)
public abstract class WaterAnimalBabyMixin extends PathfinderMob implements WaterBaby, AgeLockable {
    @Unique
    private static final EntityDataAccessor<Boolean> VBP$BABY = SynchedEntityData.defineId(WaterAnimal.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> VBP$WATER_AGE_LOCKED = SynchedEntityData.defineId(WaterAnimal.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private int vbp$age;
    @Unique
    private int vbp$forcedAge;
    @Unique
    private int vbp$forcedAgeTimer;
    @Unique
    private int vbp$waterAgeLockParticleTimer;

    protected WaterAnimalBabyMixin(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Unique
    private boolean vbp$babyCapable() {
        return WaterBaby.canBeABaby(this);
    }

    // ---- age state (native AgeableMob) ----

    @Override
    public int vbp$getAge() {
        if (this.level().isClientSide) {
            return this.entityData.get(VBP$BABY) ? -1 : 1;
        }
        return this.vbp$age;
    }

    @Override
    public void vbp$setAge(int newAge) {
        int oldAge = this.vbp$getAge();
        this.vbp$age = newAge;
        if (oldAge < 0 && newAge >= 0 || oldAge >= 0 && newAge < 0) {
            this.vbp$syncBaby();
            this.vbp$ageBoundaryReached();
        }
    }

    /**
     * Native {@code AgeableMob.ageBoundaryReached}: a mob that grows up in a boat too small for it climbs out. The synced
     * baby flag has refreshed the box by now, as native's DATA_BABY_ID update does before this call.
     */
    @Unique
    private void vbp$ageBoundaryReached() {
        if (this.vbp$babyCapable() && WaterBaby.on() && !this.isBaby() && this.isPassenger()
            && this.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat boat && !boat.hasEnoughSpaceFor(this)) {
            this.stopRiding();
        }
    }

    @Override
    public int vbp$getForcedAge() {
        return this.vbp$forcedAge;
    }

    /** Native {@code AgeableMob.ageUp(int, boolean)} (including its zero delta, {@code age - age}). */
    @Override
    public void vbp$ageUp(int seconds, boolean forced) {
        int age = this.vbp$getAge();
        age += seconds * 20;
        if (age > 0) {
            age = 0;
        }
        int delta = 0;
        this.vbp$setAge(age);
        if (forced) {
            this.vbp$forcedAge += delta;
            if (this.vbp$forcedAgeTimer == 0) {
                this.vbp$forcedAgeTimer = 40;
            }
        }
        if (this.vbp$getAge() == 0) {
            this.vbp$setAge(this.vbp$forcedAge);
        }
    }

    @Override
    public boolean vbp$canAgeUp() {
        return this.isBaby() && !this.vbp$isAgeLocked();
    }

    /** Server side: the synced flag is the effective baby state, so a client renders what the server's switch decides. */
    @Unique
    private void vbp$syncBaby() {
        if (!this.level().isClientSide) {
            this.entityData.set(VBP$BABY, this.isBaby());
        }
    }

    @Override
    public boolean isBaby() {
        if (!this.vbp$babyCapable()) {
            return super.isBaby();
        }
        if (this.level().isClientSide) {
            return this.entityData.get(VBP$BABY);
        }
        return WaterBaby.on() && this.vbp$age < 0;
    }

    @Override
    public void setBaby(boolean baby) {
        if (this.vbp$babyCapable() && WaterBaby.on()) {
            this.vbp$setAge(baby ? AgeableMob.BABY_START_AGE : 0);
        } else {
            super.setBaby(baby);
        }
    }

    // ---- age lock (AgeLockable, used by the golden dandelion helpers) ----

    @Override
    public boolean vbp$isAgeLocked() {
        return this.entityData.get(VBP$WATER_AGE_LOCKED);
    }

    @Override
    public void vbp$setAgeLocked(boolean locked) {
        this.entityData.set(VBP$WATER_AGE_LOCKED, locked);
    }

    @Override
    public int vbp$ageLockParticleTimer() {
        return this.vbp$waterAgeLockParticleTimer;
    }

    @Override
    public void vbp$setAgeLockParticleTimer(int ticks) {
        this.vbp$waterAgeLockParticleTimer = ticks;
    }

    // ---- 1.21.1 WaterAnimal has none of these methods; each calls up the chain ----

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VBP$BABY, false);
        builder.define(VBP$WATER_AGE_LOCKED, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        if (VBP$BABY.equals(accessor)) {
            this.refreshDimensions();
        }
        super.onSyncedDataUpdated(accessor);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.vbp$babyCapable()) {
            tag.putInt("Age", this.vbp$age);
            tag.putInt("ForcedAge", this.vbp$forcedAge);
            tag.putBoolean("AgeLocked", this.vbp$isAgeLocked());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (this.vbp$babyCapable()) {
            this.vbp$setAge(tag.getInt("Age"));
            this.vbp$forcedAge = tag.getInt("ForcedAge");
            this.vbp$setAgeLocked(tag.getBoolean("AgeLocked"));
        }
    }

    /** Native {@code AgeableMob.aiStep}. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.vbp$babyCapable()) {
            return;
        }
        if (this.level().isClientSide) {
            if (this.vbp$forcedAgeTimer > 0) {
                if (this.vbp$forcedAgeTimer % 4 == 0) {
                    this.level().addParticle(ParticleTypes.HAPPY_VILLAGER, this.getRandomX(1.0), this.getRandomY() + 0.5, this.getRandomZ(1.0), 0.0, 0.0, 0.0);
                }
                this.vbp$forcedAgeTimer--;
            }
        } else if (this.isAlive()) {
            this.vbp$syncBaby();
            if (WaterBaby.on()) {
                int age = this.vbp$getAge();
                if (this.vbp$canAgeUp()) {
                    this.vbp$setAge(++age);
                } else if (age > 0) {
                    this.vbp$setAge(--age);
                }
            }
        }
        this.vbp$waterAgeLockParticleTimer = AgeLock.makeAgeLockedParticle(this.level(), this, this.vbp$waterAgeLockParticleTimer, this.vbp$isAgeLocked());
    }

    /** Native {@code AgeableMob.finalizeSpawn}, with the squid (0.05) and dolphin (0.1) group data. */
    @Override
    @SuppressWarnings({"deprecation", "OverrideOnly"})
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        if (this.vbp$babyCapable() && WaterBaby.on()) {
            if (groupData == null) {
                groupData = new AgeableMob.AgeableMobGroupData(WaterBaby.babySpawnChance(this));
            }
            if (groupData instanceof AgeableMob.AgeableMobGroupData data) {
                if (data.isShouldSpawnBaby() && data.getGroupSize() > 0 && level.getRandom().nextFloat() <= data.getBabySpawnChance()) {
                    this.vbp$setAge(AgeableMob.BABY_START_AGE);
                }
                data.increaseGroupSizeByOne();
            }
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Native {@code AgeableMob.mobInteract}: the golden dandelion locks or unlocks a baby. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.vbp$babyCapable()) {
            ItemStack stack = player.getItemInHand(hand);
            if (AgeLock.canUseGoldenDandelion(stack, this.isBaby(), this.vbp$waterAgeLockParticleTimer, this)) {
                AgeLock.setAgeLocked(this, this::vbp$isAgeLocked, player, stack, mob -> {
                    this.vbp$setAgeLocked(!this.vbp$isAgeLocked());
                    this.vbp$setAge(AgeableMob.BABY_START_AGE);
                    this.vbp$waterAgeLockParticleTimer = AgeLock.AGE_LOCK_COOLDOWN_TICKS;
                });
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
        }
        return super.mobInteract(player, hand);
    }

    /** PAS-GW-16 (a): native {@code 1 + this.random.nextInt(3)}. */
    @Redirect(method = "getBaseExperienceReward", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/Level;random:Lnet/minecraft/util/RandomSource;"))
    private RandomSource vbp$xpRandom(Level level) {
        return ParityConfig.NATIVE_MOB_RNG_SOURCES.get() ? this.random : level.random;
    }
}
