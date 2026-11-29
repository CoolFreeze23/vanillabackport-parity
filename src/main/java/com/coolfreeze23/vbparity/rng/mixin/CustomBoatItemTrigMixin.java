package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.items.CustomBoatItem;
import com.coolfreeze23.vbparity.rng.NativeMth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** AI-SLF-D2: native double-precision trig in the boat placement view vector. */
@Mixin(value = CustomBoatItem.class, remap = false)
public abstract class CustomBoatItemTrigMixin {
    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$nativeView(Player player, float a) {
        return NativeMth.viewVector(player, a);
    }
}
