package com.coolfreeze23.vbparity.engine.mixin.client;

import com.coolfreeze23.vbparity.engine.PositionCollisionContext;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** ENG-C07: native Particle.move collides with {@code CollisionContext.positionContext(this.y)}. */
@Mixin(Particle.class)
public abstract class ParticleCollisionContextMixin {
    @Shadow
    protected double y;

    @WrapOperation(method = "move", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$positionContext(Entity entity, Vec3 movement, AABB box, Level level, List<?> colliders, Operation<Vec3> original) {
        if (entity != null || !ParityConfig.on(ParityConfig.NATIVE_PARTICLE_POSITION_CONTEXT)) {
            return original.call(entity, movement, box, level, colliders);
        }
        PositionCollisionContext.PARTICLE.set(new PositionCollisionContext(this.y));
        try {
            return original.call(entity, movement, box, level, colliders);
        } finally {
            PositionCollisionContext.PARTICLE.remove();
        }
    }
}
