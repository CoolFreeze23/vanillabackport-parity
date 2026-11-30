package com.coolfreeze23.vbparity.spawn;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.spawn.mixin.ConversionAgeableAccessor;
import com.coolfreeze23.vbparity.spawn.mixin.ConversionEntityAccessor;
import com.coolfreeze23.vbparity.spawn.mixin.ConversionLivingAccessor;
import com.coolfreeze23.vbparity.spawn.mixin.ConversionMobAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jetbrains.annotations.Nullable;

/**
 * Port of native 26.2 mob conversion: {@code Mob.convertTo(type, ConversionParams, reason, after)} with
 * {@code ConversionType.SINGLE} and {@code SPLIT_ON_DEATH} and their shared {@code convertCommon}, in native order.
 * {@code ConversionParams.single(mob, keepEquipment, preserveCanPickUpLoot)} carries the converting mob's team.
 * Native also copies the {@code custom_data} component; 1.21.1 mobs have no entity custom data, so only the name is copied.
 */
public final class NativeConversion {
    private NativeConversion() {
    }

    public static boolean enabled() {
        return ParityConfig.NATIVE_MOB_CONVERSIONS.get();
    }

    /** Native {@code Mob.convertTo} with SINGLE: create, convert, add to the level, then discard the old mob. */
    @Nullable
    public static <T extends Mob> T convertSingle(Mob from, EntityType<T> type, boolean keepEquipment, boolean preserveCanPickUpLoot) {
        if (from.isRemoved()) {
            return null;
        }
        T to = type.create(from.level());
        if (to == null) {
            return null;
        }
        single(from, to, keepEquipment, preserveCanPickUpLoot);
        from.level().addFreshEntity(to);
        from.discard();
        return to;
    }

    /** Native {@code ConversionType.SINGLE.convert}. */
    public static void single(Mob from, Mob to, boolean keepEquipment, boolean preserveCanPickUpLoot) {
        PlayerTeam team = from.getTeam();
        Entity rootPassenger = from.getFirstPassenger();
        to.copyPosition(from);
        to.setDeltaMovement(from.getDeltaMovement());
        if (rootPassenger != null) {
            rootPassenger.stopRiding();
            ((ConversionEntityAccessor) rootPassenger).vbp$setBoardingCooldown(0);
            for (Entity passenger : new ArrayList<>(to.getPassengers())) {
                passenger.stopRiding();
                passenger.remove(Entity.RemovalReason.DISCARDED);
            }
            rootPassenger.startRiding(to);
        }

        Entity vehicle = from.getVehicle();
        if (vehicle != null) {
            from.stopRiding();
            // native ConversionType: startRiding(vehicle, false, false), no mount event (ENG-D01)
            com.coolfreeze23.vbparity.engine.NativeRiding.silently(() -> to.startRiding(vehicle, false));
        }

        if (keepEquipment) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = from.getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    to.setItemSlot(slot, stack.copyAndClear());
                    to.setDropChance(slot, ((ConversionMobAccessor) from).vbp$getEquipmentDropChance(slot));
                }
            }
        }

        to.fallDistance = from.fallDistance;
        ((ConversionEntityAccessor) to).vbp$setSharedFlag(7, from.isFallFlying());
        ((ConversionLivingAccessor) to).vbp$setLastHurtByPlayerTime(((ConversionLivingAccessor) from).vbp$getLastHurtByPlayerTime());
        to.hurtTime = from.hurtTime;
        to.yBodyRot = from.yBodyRot;
        to.setOnGround(from.onGround());
        from.getSleepingPos().ifPresent(to::setSleepingPos);
        Entity leashHolder = from.getLeashHolder();
        if (leashHolder != null) {
            to.setLeashedTo(leashHolder, true);
        }

        common(from, to, preserveCanPickUpLoot, team);
    }

    /** Native {@code ConversionType.SPLIT_ON_DEATH.convert}, for one split child. */
    public static void splitOnDeath(Mob from, Mob to, @Nullable PlayerTeam team) {
        Entity rootPassenger = from.getFirstPassenger();
        if (rootPassenger != null) {
            rootPassenger.stopRiding();
        }
        if (from.getLeashHolder() != null) {
            from.dropLeash(true, true);
        }
        common(from, to, false, team);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void common(Mob from, Mob to, boolean preserveCanPickUpLoot, @Nullable PlayerTeam team) {
        to.setAbsorptionAmount(from.getAbsorptionAmount());
        for (MobEffectInstance effect : List.copyOf(from.getActiveEffects())) {
            to.addEffect(new MobEffectInstance(effect));
        }

        if (from.isBaby()) {
            to.setBaby(true);
        }

        if (from instanceof AgeableMob oldAgeable && to instanceof AgeableMob convertedAgeable) {
            convertedAgeable.setAge(oldAgeable.getAge());
            ((ConversionAgeableAccessor) convertedAgeable).vbp$setForcedAge(((ConversionAgeableAccessor) oldAgeable).vbp$getForcedAge());
            ((ConversionAgeableAccessor) convertedAgeable).vbp$setForcedAgeTimer(((ConversionAgeableAccessor) oldAgeable).vbp$getForcedAgeTimer());
        }

        Brain<?> oldBrain = from.getBrain();
        Brain convertedBrain = to.getBrain();
        if (oldBrain.checkMemory(MemoryModuleType.ANGRY_AT, MemoryStatus.REGISTERED) && oldBrain.hasMemoryValue(MemoryModuleType.ANGRY_AT)) {
            convertedBrain.setMemory(MemoryModuleType.ANGRY_AT, oldBrain.getMemory(MemoryModuleType.ANGRY_AT));
        }

        if (preserveCanPickUpLoot) {
            to.setCanPickUpLoot(from.canPickUpLoot());
        }

        to.setLeftHanded(from.isLeftHanded());
        to.setNoAi(from.isNoAi());
        if (from.isPersistenceRequired()) {
            to.setPersistenceRequired();
        }

        to.setCustomNameVisible(from.isCustomNameVisible());
        to.setSharedFlagOnFire(from.isOnFire());
        to.setInvulnerable(from.isInvulnerable());
        to.setNoGravity(from.isNoGravity());
        to.setPortalCooldown(from.getPortalCooldown());
        to.setSilent(from.isSilent());
        from.getTags().forEach(to::addTag);
        Component name = from.getCustomName();
        if (name != null) {
            to.setCustomName(name);
        }

        if (team != null) {
            Scoreboard scoreboard = to.level().getScoreboard();
            scoreboard.addPlayerToTeam(to.getStringUUID(), team);
            if (from.getTeam() != null && from.getTeam() == team) {
                scoreboard.removePlayerFromTeam(from.getStringUUID(), team);
            }
        }

        if (from instanceof Zombie fromZombie && fromZombie.canBreakDoors() && to instanceof Zombie toZombie) {
            toZombie.setCanBreakDoors(true);
        }
    }
}
