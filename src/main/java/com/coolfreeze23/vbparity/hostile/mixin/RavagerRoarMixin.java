package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-I07: the current game's ravager roar. On the server it hits (6, not illagers) and pushes every live
 * non-ravager within 4 blocks except players, skips armour stands while mob griefing is off, and sends entity event
 * 69; the client then shows the particles and pushes the entities it controls (the local player). The client no longer
 * roars by itself, and the server makes no particle draws on the ravager's random.
 */
@Mixin(Ravager.class)
public abstract class RavagerRoarMixin extends Raider {
    @Unique
    private static final Predicate<Entity> VBP_ROAR_WITH_GRIEFING = entity -> !(entity instanceof Ravager) && entity.isAlive();
    @Unique
    private static final Predicate<Entity> VBP_ROAR_WITHOUT_GRIEFING = entity -> VBP_ROAR_WITH_GRIEFING.test(entity)
        && entity.getType() != EntityType.ARMOR_STAND;
    @Unique
    private static final byte VBP_ROAR_EVENT = 69;

    protected RavagerRoarMixin(EntityType<? extends Raider> type, Level level) {
        super(type, level);
    }

    @Shadow
    private void strongKnockback(Entity entity) {
        throw new AssertionError();
    }

    @Inject(method = "roar", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeRoar(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_RAVAGER_ROAR.get()) {
            return;
        }
        ci.cancel();
        if (this.isAlive() && this.level() instanceof ServerLevel level) {
            Predicate<Entity> targetSelector = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) ? VBP_ROAR_WITH_GRIEFING : VBP_ROAR_WITHOUT_GRIEFING;
            for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.0), targetSelector)) {
                if (!(entity instanceof AbstractIllager)) {
                    entity.hurt(this.damageSources().mobAttack(this), 6.0F);
                }
                if (!(entity instanceof Player)) {
                    this.strongKnockback(entity);
                }
            }
            this.gameEvent(GameEvent.ENTITY_ACTION);
            level.broadcastEntityEvent(this, VBP_ROAR_EVENT);
        }
    }

    @Inject(method = "handleEntityEvent", at = @At("HEAD"), cancellable = true)
    private void vbp$roarOnClient(byte id, CallbackInfo ci) {
        if (id != VBP_ROAR_EVENT || !ParityConfig.NATIVE_RAVAGER_ROAR.get()) {
            return;
        }
        Vec3 center = this.getBoundingBox().getCenter();
        for (int i = 0; i < 40; i++) {
            double velocityX = this.random.nextGaussian() * 0.2;
            double velocityY = this.random.nextGaussian() * 0.2;
            double velocityZ = this.random.nextGaussian() * 0.2;
            this.level().addParticle(ParticleTypes.POOF, center.x, center.y, center.z, velocityX, velocityY, velocityZ);
        }
        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.0),
            e -> !(e instanceof Ravager) && e.isAlive() && e.isControlledByLocalInstance())) {
            this.strongKnockback(entity);
        }
        super.handleEntityEvent(id);
        ci.cancel();
    }
}
