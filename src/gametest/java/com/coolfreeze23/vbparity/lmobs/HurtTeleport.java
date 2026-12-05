package com.coolfreeze23.vbparity.lmobs;

import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Makes one mob's hurt teleport land at a fixed spot: the enderman's own teleport is redirected there, and when its
 * random roll skips the teleport (1 in 10) or finds no ground, the hurt still moves it there. The outcome is the same
 * every run.
 */
final class HurtTeleport {
    private final LivingEntity mob;
    private final Vec3 target;
    private final Consumer<LivingDamageEvent.Post> hurtListener = this::onHurt;
    private final Consumer<EntityTeleportEvent.EnderEntity> teleportListener = this::onEnderTeleport;
    boolean hurt;

    HurtTeleport(LivingEntity mob, Vec3 target) {
        this.mob = mob;
        this.target = target;
    }

    private void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() == this.mob) {
            this.hurt = true;
            this.mob.teleportTo(this.target.x, this.target.y, this.target.z);
        }
    }

    private void onEnderTeleport(EntityTeleportEvent.EnderEntity event) {
        if (event.getEntityLiving() == this.mob) {
            event.setTargetX(this.target.x);
            event.setTargetY(this.target.y);
            event.setTargetZ(this.target.z);
        }
    }

    HurtTeleport start() {
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingDamageEvent.Post.class, this.hurtListener);
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, EntityTeleportEvent.EnderEntity.class, this.teleportListener);
        return this;
    }

    void stop() {
        NeoForge.EVENT_BUS.unregister(this.hurtListener);
        NeoForge.EVENT_BUS.unregister(this.teleportListener);
    }
}
