package com.coolfreeze23.vbparity.vhand.mixin.client;

import com.coolfreeze23.vbparity.vhand.ViewBob;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** See {@link ViewBob}. Tracked always (cheap); read by GameRendererViewBobMixin only while the switch is on. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerViewBobMixin extends AbstractClientPlayer implements ViewBob {
    @Unique
    private float vbp$walkDist;
    @Unique
    private float vbp$walkDistO;
    @Unique
    private float vbp$bob;
    @Unique
    private float vbp$bobO;
    @Unique
    private double vbp$moveX;
    @Unique
    private double vbp$moveZ;

    protected LocalPlayerViewBobMixin(ClientLevel level, GameProfile profile) {
        super(level, profile);
    }

    /** Native AbstractClientPlayer.tick: clientAvatarState.tick (walkDistO = walkDist) before super.tick. */
    @Inject(method = "tick", at = @At("HEAD"))
    private void vbp$tickWalk(CallbackInfo ci) {
        this.vbp$walkDistO = this.vbp$walkDist;
    }

    @Inject(method = "move", at = @At("HEAD"))
    private void vbp$moveStart(MoverType type, Vec3 delta, CallbackInfo ci) {
        this.vbp$moveX = this.getX();
        this.vbp$moveZ = this.getZ();
    }

    /** Native LocalPlayer.move: addWalkedDistance(Mth.length(deltaX, deltaZ) * 0.6F). */
    @Inject(method = "move", at = @At("TAIL"))
    private void vbp$moveEnd(MoverType type, Vec3 delta, CallbackInfo ci) {
        float dx = (float) (this.getX() - this.vbp$moveX);
        float dz = (float) (this.getZ() - this.vbp$moveZ);
        this.vbp$walkDist += Mth.length(dx, dz) * 0.6F;
    }

    /** Native AbstractClientPlayer.aiStep: updateBob() before Player.aiStep moves the player. */
    @Inject(method = "aiStep", at = @At("HEAD"))
    private void vbp$updateBob(CallbackInfo ci) {
        float target;
        if (this.onGround() && !this.isDeadOrDying() && !this.isSwimming()) {
            target = Math.min(0.1F, (float) this.getDeltaMovement().horizontalDistance());
        } else {
            target = 0.0F;
        }
        this.vbp$bobO = this.vbp$bob;
        this.vbp$bob = this.vbp$bob + (target - this.vbp$bob) * 0.4F;
    }

    /** Native AbstractClientPlayer.rideTick: resetBob. */
    @Inject(method = "rideTick", at = @At("TAIL"))
    private void vbp$resetBob(CallbackInfo ci) {
        this.vbp$bobO = this.vbp$bob;
        this.vbp$bob = 0.0F;
    }

    @Override
    public float vbp$walkDist() {
        return this.vbp$walkDist;
    }

    @Override
    public float vbp$walkDistO() {
        return this.vbp$walkDistO;
    }

    @Override
    public float vbp$bob() {
        return this.vbp$bob;
    }

    @Override
    public float vbp$bobO() {
        return this.vbp$bobO;
    }
}
