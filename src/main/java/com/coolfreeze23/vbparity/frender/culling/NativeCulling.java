package com.coolfreeze23.vbparity.frender.culling;

import com.coolfreeze23.vbparity.frender.FRender;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.phys.AABB;

/**
 * FIN-RENDER-12: the current game's culling boxes and near-camera hiding. 1.21.1 keeps the culling box on the entity
 * ({@code Entity.getBoundingBoxForCulling}), the current game on the renderer; both are only used to cull rendering.
 */
public final class NativeCulling {
    /** Native ThrowableProjectile / EyeOfEnder: hidden for the first 2 ticks within 3.5 blocks of the camera position. */
    public static final double MIN_CAMERA_DISTANCE_SQUARED = 12.25;

    private NativeCulling() {
    }

    /** Native AbstractMinecartRenderer.getBoundingBoxForCulling: grown upwards by 3/4 of the display offset when a block is shown. */
    public static AABB minecartBox(AbstractMinecart cart) {
        AABB box = cart.getBoundingBox();
        return !cart.getDisplayBlockState().isAir() ? box.expandTowards(0.0, cart.getDisplayOffset() * 0.75F / 16.0F, 0.0) : box;
    }

    /** Native ThrownTridentRenderer.getBoundingBoxForCulling: the entity box grown by 1.5 blocks. */
    public static AABB entityBox(Entity entity, AABB box) {
        return entity instanceof ThrownTrident ? box.inflate(1.5) : box;
    }

    /** True when the current game does not draw this projectile yet: its first 2 ticks within 3.5 blocks of the camera. */
    public static boolean hiddenNearCamera(Entity entity, double distanceToCameraSq) {
        return FRender.entityCulling() && entity.tickCount < 2 && distanceToCameraSq < MIN_CAMERA_DISTANCE_SQUARED;
    }
}
