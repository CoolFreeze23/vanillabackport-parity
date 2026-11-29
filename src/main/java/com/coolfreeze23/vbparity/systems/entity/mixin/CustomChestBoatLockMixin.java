package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.blackgear.vanillabackport.common.level.entities.boat.CustomChestBoat;
import com.coolfreeze23.vbparity.systems.entity.NativeEntityTypes;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** SYS-30: VB's pale oak and poplar chest boats as native types keep their wood fixed (a saved {@code BoatType} is ignored). */
@Mixin(CustomChestBoat.class)
public abstract class CustomChestBoatLockMixin {
    @ModifyVariable(method = "setBoatType", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation vbp$fixedWood(ResourceLocation variant) {
        ResourceLocation fixed = NativeEntityTypes.fixedCustomWood(((CustomChestBoat) (Object) this).getType());
        return fixed != null ? fixed : variant;
    }
}
