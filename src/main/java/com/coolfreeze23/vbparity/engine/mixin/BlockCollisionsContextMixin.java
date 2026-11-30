package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.PositionCollisionContext;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ENG-C07: while a particle collides, an entity-less block collision search uses the particle's position context. */
@Mixin(BlockCollisions.class)
public abstract class BlockCollisionsContextMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/CollisionContext;empty()Lnet/minecraft/world/phys/shapes/CollisionContext;"))
    private CollisionContext vbp$particleContext(CollisionContext empty) {
        PositionCollisionContext particle = PositionCollisionContext.PARTICLE.get();
        return particle != null ? particle : empty;
    }
}
