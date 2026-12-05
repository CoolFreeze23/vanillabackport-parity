package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.fnet.EntityMotionSync;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-SERVER-35: the velocity this packet was built from, before the 1.21.1 ±3.9 clamp. */
@Mixin(ClientboundSetEntityMotionPacket.class)
public abstract class SetEntityMotionPacketFnetMixin implements EntityMotionSync.Holder {
    @Unique
    @Nullable
    private Vec3 vbp$fullMotion;

    @Inject(method = "<init>(ILnet/minecraft/world/phys/Vec3;)V", at = @At("TAIL"))
    private void vbp$keepFullMotion(int id, Vec3 deltaMovement, CallbackInfo ci) {
        this.vbp$fullMotion = deltaMovement;
    }

    @Nullable
    @Override
    public Vec3 vbp$fullMotion() {
        return this.vbp$fullMotion;
    }

    @Override
    public void vbp$setFullMotion(@Nullable Vec3 motion) {
        this.vbp$fullMotion = motion;
    }
}
