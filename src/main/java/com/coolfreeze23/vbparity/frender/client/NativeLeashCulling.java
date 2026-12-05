package com.coolfreeze23.vbparity.frender.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.phys.AABB;

/** FIN-RENDER-12, client side: the native leash rule of EntityRenderer.shouldRender and the renderers' near-camera rule. */
public final class NativeLeashCulling {
    private NativeLeashCulling() {
    }

    /**
     * Native EntityRenderer.shouldRender: a leashed entity whose own box is off-screen is still drawn when its holder's
     * box or the box spanning both is in view (1.21.1 only tests the holder's box).
     */
    public static boolean visible(boolean result, Entity entity, Frustum frustum, double camX, double camY, double camZ) {
        if (result || !FRender.entityCulling() || entity.noCulling || !(entity instanceof Leashable leashable)) {
            return result;
        }
        Entity holder = leashable.getLeashHolder();
        if (holder == null || !entity.shouldRender(camX, camY, camZ)) {
            return result;
        }
        AABB box = entity.getBoundingBoxForCulling().inflate(0.5);
        if (box.hasNaN() || box.getSize() == 0.0) {
            box = new AABB(entity.getX() - 2.0, entity.getY() - 2.0, entity.getZ() - 2.0, entity.getX() + 2.0, entity.getY() + 2.0, entity.getZ() + 2.0);
        }
        return frustum.isVisible(box.minmax(holder.getBoundingBoxForCulling()));
    }

    /**
     * Whether the renderer's own 1.21.1 test (camera entity closer than 3.5 blocks during the first 2 ticks) is replaced
     * by the entity's native shouldRenderAtSqrDistance, which measures from the camera position.
     */
    public static boolean nativeNearCamera(Entity entity) {
        if (entity instanceof ThrowableProjectile || entity instanceof EyeOfEnder) {
            return FRender.entityCulling();
        }
        return entity instanceof Fireball && ParityConfig.on(ParityConfig.NATIVE_FIREBALL_RENDER);
    }
}
