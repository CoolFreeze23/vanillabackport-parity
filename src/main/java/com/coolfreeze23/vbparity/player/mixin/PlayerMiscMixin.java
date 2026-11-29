package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.common.math.IntMath;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Player parts of the current game.
 * <ul>
 *   <li>VP-HX11 (native_player_fixes): XP levels add with saturation (IntMath.saturatedAdd) instead of wrapping.</li>
 *   <li>VP-DM13 (native_shield_break_sound): no extra shield-break sound on top of the break event's.</li>
 * </ul>
 */
@Mixin(Player.class)
public abstract class PlayerMiscMixin {
    @Shadow
    public int experienceLevel;

    @Inject(method = "giveExperienceLevels", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;experienceLevel:I", opcode = 180, ordinal = 0))
    private void vbp$rememberLevel(int levels, CallbackInfo ci, @Share("vbpOldLevel") LocalIntRef old) {
        old.set(this.experienceLevel);
    }

    @Inject(method = "giveExperienceLevels", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;experienceLevel:I", opcode = 181, ordinal = 0, shift = At.Shift.AFTER))
    private void vbp$saturatedAdd(int levels, CallbackInfo ci, @Local(argsOnly = true) int added, @Share("vbpOldLevel") LocalIntRef old) {
        if (ParityConfig.NATIVE_PLAYER_FIXES.get()) {
            this.experienceLevel = IntMath.saturatedAdd(old.get(), added);
        }
    }

    @WrapWithCondition(method = "hurtCurrentlyUsedShield", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
    private boolean vbp$noSecondShieldSound(Player self, SoundEvent sound, float volume, float pitch) {
        return !ParityConfig.NATIVE_SHIELD_BREAK_SOUND.get();
    }
}
