package com.coolfreeze23.vbparity.sweep.mobs.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.sweep.mobs.ExplosionBlockParticles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Port of the native {@code ClientExplosionTracker}: the block particles of every explosion received this tick are spawned
 * on the client level's next tick end, at most 512 in total, picked by block count, at random points inside each
 * explosion's radius that are in air. Particles setting other than "all" drops them, as native.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT)
public final class ClientExplosionTracker {
    private static final int MAX_PARTICLES_PER_TICK = 512;
    private static final List<ExplosionBlockParticles.Payload> EXPLOSIONS = new ArrayList<>();

    private ClientExplosionTracker() {
    }

    public static void track(ExplosionBlockParticles.Payload payload) {
        if (ExplosionBlockParticles.totalWeight(payload.particles()) > 0) {
            EXPLOSIONS.add(payload);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ClientLevel level) {
            tick(level);
        }
    }

    private static void tick(ClientLevel level) {
        if (Minecraft.getInstance().options.particles().get() != ParticleStatus.ALL) {
            EXPLOSIONS.clear();
            return;
        }
        int totalBlocks = 0;
        for (ExplosionBlockParticles.Payload explosion : EXPLOSIONS) {
            totalBlocks += explosion.blockCount();
        }
        int totalParticles = Math.min(totalBlocks, MAX_PARTICLES_PER_TICK);
        RandomSource random = level.getRandom();
        for (int i = 0; i < totalParticles; i++) {
            int selection = random.nextInt(totalBlocks);
            for (ExplosionBlockParticles.Payload explosion : EXPLOSIONS) {
                selection -= explosion.blockCount();
                if (selection < 0) {
                    addParticle(level, explosion);
                    break;
                }
            }
        }
        EXPLOSIONS.clear();
    }

    private static void addParticle(ClientLevel level, ExplosionBlockParticles.Payload explosion) {
        RandomSource random = level.getRandom();
        Vec3 center = explosion.center();
        Vec3 direction = new Vec3(random.nextFloat() * 2.0F - 1.0F, random.nextFloat() * 2.0F - 1.0F, random.nextFloat() * 2.0F - 1.0F).normalize();
        float radius = (float) Math.cbrt(random.nextFloat()) * explosion.radius();
        Vec3 local = direction.scale(radius);
        Vec3 pos = center.add(local);
        if (level.getBlockState(BlockPos.containing(pos)).isAir()) {
            float speed = 0.5F / (radius / explosion.radius() + 0.1F) * random.nextFloat() * random.nextFloat() + 0.3F;
            ExplosionBlockParticles.Info info = ExplosionBlockParticles.pick(explosion.particles(), random);
            Vec3 particlePos = center.add(local.scale(info.scaling()));
            Vec3 velocity = direction.scale(speed * info.speed());
            level.addParticle(info.particle(), particlePos.x(), particlePos.y(), particlePos.z(), velocity.x(), velocity.y(), velocity.z());
        }
    }
}
