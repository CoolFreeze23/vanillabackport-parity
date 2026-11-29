package com.coolfreeze23.vbparity.etrade.golden;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.camel.CamelHusk;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.ZombieNautilus;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.animal.horse.ZombieHorse;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ports of the native age lock helpers in {@code AgeableMob} (26.2). */
public final class AgeLock {
    /** Native {@code AgeableMob.AGE_LOCK_COOLDOWN_TICKS} (also the particle time). */
    public static final int AGE_LOCK_COOLDOWN_TICKS = 40;

    private AgeLock() {
    }

    /** The golden_dandelion switch: the age lock is native behaviour only while it is on. */
    public static boolean on() {
        return GoldenDandelion.on();
    }

    public static boolean isAgeLocked(Entity entity) {
        return entity instanceof AgeLockable lockable && lockable.vbp$isAgeLocked();
    }

    /** Native {@code canBeABaby()} (false for camel husks and zombie nautiluses, see NeverBabyMixin). */
    public static boolean canBeABaby(AgeableMob mob) {
        return !(mob instanceof CamelHusk) && !(mob instanceof ZombieNautilus);
    }

    /** Native {@code AgeableMob.canAgeUp()}: {@code isBaby() && !isAgeLocked()}; skeleton and zombie horses never. */
    public static boolean canAgeUp(AgeableMob mob) {
        if (mob instanceof SkeletonHorse || mob instanceof ZombieHorse) {
            return false;
        }
        return mob.isBaby() && !isAgeLocked(mob);
    }

    /** Native {@code getBabyStartAge()}: -24000, the sniffer -48000. */
    public static int babyStartAge(AgeableMob mob) {
        return mob instanceof Sniffer ? -48000 : -24000;
    }

    /** Native {@code AgeableMob.canUseGoldenDandelion} (only while the switch is on). */
    public static boolean canUseGoldenDandelion(ItemStack itemInHand, boolean isBaby, int cooldown, Mob mob) {
        return on() && GoldenDandelion.is(itemInHand) && isBaby && cooldown == 0 && !mob.getType().is(GoldenDandelion.CANNOT_BE_AGE_LOCKED);
    }

    /** Native {@code AgeableMob.setAgeLocked(Mob, Supplier, Player, ItemStack, Consumer)}. */
    public static void setAgeLocked(Mob mob, Supplier<Boolean> isAgeLocked, Player player, ItemStack itemInHand, Consumer<Mob> setAgeLockData) {
        setAgeLockData.accept(mob);
        itemInHand.consume(1, player);
        boolean locked = isAgeLocked.get();
        if (locked) {
            mob.setPersistenceRequired();
        }
        SoundEvent sound = GoldenDandelion.sound(locked);
        mob.level().playSound(null, mob.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Native {@code AgeableMob.makeAgeLockedParticle}. */
    public static int makeAgeLockedParticle(Level level, Mob mob, int ageLockParticleTimer, boolean isAgeLocked) {
        if (ageLockParticleTimer > 0) {
            if (level.isClientSide() && ageLockParticleTimer % 2 == 0) {
                float yParticleOffset = isAgeLocked ? 0.2F : 0.0F;
                // Native Entity.getRandomY(0.2) (1.21.1 lacks the overload): getY((2 * nextDouble() - 1) * 0.2).
                double x = mob.getRandomX(1.0);
                double y = mob.getY((2.0 * mob.getRandom().nextDouble() - 1.0) * 0.2) + mob.getBbHeight() + yParticleOffset;
                Vec3 spawnPosition = new Vec3(x, y, mob.getRandomZ(1.0));
                ParticleOptions particle = GoldenDandelion.particle(isAgeLocked);
                if (particle != null) {
                    level.addParticle(particle, spawnPosition.x, spawnPosition.y, spawnPosition.z, 0.0, 0.0, 0.0);
                }
            }
            ageLockParticleTimer--;
        }
        return ageLockParticleTimer;
    }
}
