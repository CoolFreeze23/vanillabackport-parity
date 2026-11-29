package com.coolfreeze23.vbparity.rng.mixin.client;

import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in VB's merged spear pick (view vector at the partial tick). Applied after VB's mixin (priority) so the merged method exists. */
@Mixin(value = GameRenderer.class, priority = 1100)
public abstract class GameRendererSpearPickTrigMixin {
    @Redirect(remap = false, method = "vb$pick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 vbp$nativeView(Entity entity, float a) {
        return NativeMth.viewVector(entity, a);
    }
}
