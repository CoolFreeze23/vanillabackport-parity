package com.coolfreeze23.vbparity.player.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client sprint and flight rules of the current game's LocalPlayer.
 * <ul>
 *   <li>VP-MV06 (native_sprint_rules): the double-tap starts a sprint in mid-air; pressing back clears the double-tap
 *   window; a creative flyer keeps sprinting in shallow water; blindness, hunger (food 6 or less without mayfly) or a
 *   vehicle that cannot sprint stop an ongoing run or swim sprint.</li>
 *   <li>VP-MV13 (native_flight_toggle): creative flight cannot be toggled while riding something that cannot jump.</li>
 * </ul>
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSprintMixin extends AbstractClientPlayer {
    @Shadow
    public Input input;
    @Shadow
    protected int sprintTriggerTime;

    protected LocalPlayerSprintMixin(ClientLevel level, GameProfile profile) {
        super(level, profile);
    }

    @Shadow
    private boolean vehicleCanSprint(Entity vehicle) {
        throw new AssertionError();
    }

    @Shadow
    public abstract net.minecraft.world.entity.PlayerRideableJumping jumpableVehicle();

    /** flag5 (on ground / vehicle on ground): native has no ground requirement for the double-tap. */
    @ModifyVariable(method = "aiStep", at = @At(value = "STORE"), ordinal = 5)
    private boolean vbp$doubleTapInAir(boolean grounded) {
        return grounded || ParityConfig.NATIVE_SPRINT_RULES.get();
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;canStartSprinting()Z", ordinal = 0))
    private void vbp$backClearsWindow(CallbackInfo ci) {
        if (ParityConfig.NATIVE_SPRINT_RULES.get() && this.input.down) {
            this.sprintTriggerTime = 0;
        }
    }

    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isInWater()Z", ordinal = 0),
        slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;hasEnoughFoodToStartSprinting()Z")))
    private boolean vbp$flyingSprintsInShallowWater(LocalPlayer self, Operation<Boolean> original) {
        return original.call(self) && !(ParityConfig.NATIVE_SPRINT_RULES.get() && self.getAbilities().flying);
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;mayFly()Z", ordinal = 0))
    private void vbp$stopImpossibleSprint(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_SPRINT_RULES.get() || !this.isSprinting()) {
            return;
        }
        boolean possible = !this.hasEffect(MobEffects.BLINDNESS)
            && (this.isPassenger() ? this.vehicleCanSprint(this.getVehicle()) : this.getFoodData().getFoodLevel() > 6.0F || this.mayFly());
        if (!possible) {
            this.setSprinting(false);
        }
    }

    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSwimming()Z", ordinal = 2))
    private boolean vbp$noFlightToggleOnVehicle(LocalPlayer self, Operation<Boolean> original) {
        return original.call(self) || ParityConfig.NATIVE_FLIGHT_TOGGLE.get() && self.getVehicle() != null && this.jumpableVehicle() == null;
    }
}
