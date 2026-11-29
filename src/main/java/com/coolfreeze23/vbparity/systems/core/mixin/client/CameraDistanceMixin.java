package com.coolfreeze23.vbparity.systems.core.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeAttributes;
import net.minecraft.client.Camera;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.BlockGetter;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-19: native third-person distance {@code max(scale * camera_distance, mountScale * mount camera_distance)}, where
 * the camera entity's distance still goes through NeoForge's detached-camera hook. Runs before the happy-ghast special
 * cases (ghast package, VB), which it covers through the happy ghast's camera_distance 8.
 */
@Mixin(value = Camera.class, priority = 800)
public abstract class CameraDistanceMixin {
    @Shadow
    protected abstract void move(float zoom, float dy, float dx);

    @Shadow
    protected abstract float getMaxZoom(float maxZoom);

    @Inject(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"), cancellable = true)
    private void vbp$nativeCameraDistance(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        if (!com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_ATTRIBUTES) || NativeAttributes.cameraDistance() == null) {
            return;
        }
        float cameraScale = 1.0F;
        float cameraDistance = 4.0F;
        if (entity instanceof LivingEntity living) {
            cameraScale = living.getScale();
            cameraDistance = vbp$distance(living, 4.0F);
        }
        float camera = ClientHooks.getDetachedCameraDistance((Camera) (Object) this, thirdPersonReverse, cameraScale, cameraDistance) * cameraScale;
        float mount = camera;
        if (entity.isPassenger() && entity.getVehicle() instanceof LivingEntity vehicle) {
            mount = vehicle.getScale() * vbp$distance(vehicle, cameraDistance);
        }
        this.move(-this.getMaxZoom(Math.max(camera, mount)), 0.0F, 0.0F);
        ci.cancel();
    }

    @Unique
    private static float vbp$distance(LivingEntity living, float fallback) {
        Holder<Attribute> holder = NativeAttributes.cameraDistance();
        AttributeInstance instance = holder == null ? null : living.getAttribute(holder);
        return instance == null ? fallback : (float) instance.getValue();
    }
}
