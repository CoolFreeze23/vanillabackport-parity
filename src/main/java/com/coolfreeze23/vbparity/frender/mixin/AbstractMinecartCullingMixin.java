package com.coolfreeze23.vbparity.frender.mixin;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.culling.NativeCulling;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-12: a minecart's culling box is the current game's (grown upwards toward the shown block, not inflated on all sides). */
@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartCullingMixin {
    @ModifyReturnValue(method = "getBoundingBoxForCulling", at = @At("RETURN"))
    private AABB vbp$nativeCullingBox(AABB box) {
        return FRender.entityCulling() ? NativeCulling.minecartBox((AbstractMinecart) (Object) this) : box;
    }
}
