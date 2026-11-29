package com.coolfreeze23.vbparity.animals.tame;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * PAS-TN-01 / PAS-TN-11: native 26.2 NeutralMob anger. The remaining time is a game-time deadline (so it runs out in
 * unloaded chunks too), refreshed every tick while any target is present for the "stay angry" mobs, and a player in
 * creative or spectator, or on Peaceful, is forgiven at once. Saves keep the 1.21.1 keys and add the native ones.
 */
public final class NativeAnger {
    public static final String END_TIME = "anger_end_time";
    public static final String ANGRY_AT = "angry_at";

    private NativeAnger() {
    }

    public static boolean on() {
        return ParityConfig.NATIVE_NEUTRAL_ANGER.get();
    }

    /** Native {@code NeutralMob.isValidPlayerTarget}. */
    public static boolean isValidPlayerTarget(LivingEntity target) {
        return target instanceof Player player && !player.isCreative() && !player.isSpectator()
            && player.level().getDifficulty() != Difficulty.PEACEFUL;
    }

    /** Native {@code Mob.getTarget()}: creative and spectator players are not targets. */
    private static LivingEntity validTarget(LivingEntity target) {
        return target instanceof Player player && (player.isCreative() || player.isSpectator()) ? null : target;
    }

    /** Native {@code NeutralMob.updatePersistentAnger}. */
    public static void update(Mob mob, ServerLevel level, boolean stayAngryIfTargetPresent) {
        NeutralMob neutral = (NeutralMob) mob;
        LivingEntity previousTarget = mob.getTarget();
        UUID persistentAngerTarget = neutral.getPersistentAngerTarget();
        if (previousTarget != null && previousTarget.isDeadOrDying() && persistentAngerTarget != null
            && persistentAngerTarget.equals(previousTarget.getUUID()) && previousTarget instanceof Mob) {
            neutral.stopBeingAngry();
        } else {
            LivingEntity target = validTarget(mob.getTarget());
            if (target != null) {
                boolean newTarget = persistentAngerTarget == null || !persistentAngerTarget.equals(target.getUUID());
                if (newTarget) {
                    neutral.setPersistentAngerTarget(target.getUUID());
                }
                if (newTarget || stayAngryIfTargetPresent) {
                    neutral.startPersistentAngerTimer();
                }
            }
            if (persistentAngerTarget != null && !neutral.isAngry()
                && (target == null || !isValidPlayerTarget(target) || !stayAngryIfTargetPresent)) {
                neutral.stopBeingAngry();
            }
            if (persistentAngerTarget != null && level.getEntity(persistentAngerTarget) instanceof Player player
                && (player.isCreative() || player.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL)) {
                neutral.stopBeingAngry();
            }
        }
        // Keep the stored remaining time (the wolf syncs it to clients) in step with the deadline.
        neutral.setRemainingPersistentAngerTime(neutral.getRemainingPersistentAngerTime());
    }

    /** Native {@code isAngryAt}; with the switch off, the 1.21.1 rule. */
    public static boolean isAngryAt(Mob mob, LivingEntity target) {
        NeutralMob neutral = (NeutralMob) mob;
        if (!mob.canAttack(target)) {
            return false;
        }
        boolean player = on() ? isValidPlayerTarget(target) : target instanceof Player;
        if (player && neutral.isAngryAtAllPlayers(target.level())) {
            return true;
        }
        return target.getUUID().equals(neutral.getPersistentAngerTarget());
    }

    /** PAS-TN-11: also write the native keys. */
    public static void save(Mob mob, CompoundTag tag) {
        if (!ParityConfig.NATIVE_MOB_DATA.get()) {
            return;
        }
        NeutralMob neutral = (NeutralMob) mob;
        int remaining = neutral.getRemainingPersistentAngerTime();
        tag.putLong(END_TIME, remaining > 0 ? mob.level().getGameTime() + remaining : -1L);
        if (neutral.getPersistentAngerTarget() != null) {
            tag.putUUID(ANGRY_AT, neutral.getPersistentAngerTarget());
        }
    }

    /**
     * Native {@code readPersistentAngerSaveData}: the deadline (or the legacy AngerTime), the anger target, and the
     * resolved target; unlike 1.21.1 it does not set the last-hurt-by mob or player. Returns false to run the 1.21.1 read.
     */
    public static boolean read(Mob mob, Level level, CompoundTag tag) {
        boolean nativeKeys = ParityConfig.NATIVE_MOB_DATA.get();
        if (!on()) {
            return false;
        }
        NeutralMob neutral = (NeutralMob) mob;
        if (nativeKeys && tag.contains(END_TIME, 4)) {
            long end = tag.getLong(END_TIME);
            neutral.setRemainingPersistentAngerTime(end > 0L ? (int) Math.max(0L, Math.min(Integer.MAX_VALUE, end - level.getGameTime())) : 0);
        } else {
            neutral.setRemainingPersistentAngerTime(tag.getInt("AngerTime"));
        }
        if (level instanceof ServerLevel server) {
            UUID uuid = nativeKeys && tag.hasUUID(ANGRY_AT) ? tag.getUUID(ANGRY_AT) : tag.hasUUID("AngryAt") ? tag.getUUID("AngryAt") : null;
            neutral.setPersistentAngerTarget(uuid);
            Entity entity = uuid != null ? server.getEntity(uuid) : null;
            mob.setTarget(entity instanceof LivingEntity living ? living : null);
        }
        return true;
    }

    /** With native anger off, still read the native keys on top of the 1.21.1 read (PAS-TN-11). */
    public static void readNativeKeysOnly(Mob mob, Level level, CompoundTag tag) {
        if (!ParityConfig.NATIVE_MOB_DATA.get()) {
            return;
        }
        NeutralMob neutral = (NeutralMob) mob;
        if (tag.contains(END_TIME, 4) && !tag.contains("AngerTime")) {
            long end = tag.getLong(END_TIME);
            neutral.setRemainingPersistentAngerTime(end > 0L ? (int) Math.max(0L, Math.min(Integer.MAX_VALUE, end - level.getGameTime())) : 0);
        }
        if (tag.hasUUID(ANGRY_AT) && !tag.hasUUID("AngryAt") && level instanceof ServerLevel) {
            neutral.setPersistentAngerTarget(tag.getUUID(ANGRY_AT));
        }
    }
}
