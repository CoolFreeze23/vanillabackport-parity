package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.systems.entity.NativeEntityTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-30: every fresh boat or potion (boat items, dispensers, player and witch throws, other mods) gets its native type
 * just before it joins the level; addFreshEntity, addDuringTeleport, addWithUUID and passenger adds all go through here.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelNativeTypeMixin {
    @Inject(method = "addEntity", at = @At("HEAD"))
    private void vbp$nativeType(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        NativeEntityTypes.remap(entity);
    }
}
