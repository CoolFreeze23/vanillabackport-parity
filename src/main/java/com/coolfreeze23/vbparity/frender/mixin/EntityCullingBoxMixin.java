package com.coolfreeze23.vbparity.frender.mixin;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.culling.NativeCulling;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-12: a thrown trident's culling box is grown by 1.5 blocks, as the current game's ThrownTridentRenderer does. */
@Mixin(Entity.class)
public abstract class EntityCullingBoxMixin {
    @ModifyReturnValue(method = "getBoundingBoxForCulling", at = @At("RETURN"))
    private AABB vbp$nativeCullingBox(AABB box) {
        return FRender.entityCulling() ? NativeCulling.entityBox((Entity) (Object) this, box) : box;
    }
}
