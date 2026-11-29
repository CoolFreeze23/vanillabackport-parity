package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The ender dragon as in the current game:
 * <ul>
 * <li>HOS-B04 ({@code native_dragon_death_parts}): during the death rise each part moves up with the body.</li>
 * <li>HOS-B05 ({@code native_dragon_saved_state}): the death finishes once the timer is 200 or more, not only at 200.</li>
 * <li>HOS-B06 ({@code native_dragon_saved_state}): the perch damage counter is saved as {@code sitting_damage_received}.</li>
 * </ul>
 * HOS-B03 (no knockback while sitting) is {@link DragonKnockbackMixin}.
 */
@Mixin(EnderDragon.class)
public abstract class EnderDragonMixin {
    @Shadow
    private float sittingDamageReceived;

    @Shadow
    public abstract EnderDragonPart[] getSubEntities();

    @Inject(method = "tickDeath", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void vbp$partsRise(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_DRAGON_DEATH_PARTS.get()) {
            return;
        }
        Vec3 deathMove = new Vec3(0.0, 0.1F, 0.0);
        for (EnderDragonPart part : this.getSubEntities()) {
            part.setOldPosAndRot();
            part.setPos(part.position().add(deathMove));
        }
    }

    @ModifyExpressionValue(method = "tickDeath", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 6,
        target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;dragonDeathTime:I"))
    private int vbp$finishPast200(int dragonDeathTime) {
        return dragonDeathTime >= 200 && ParityConfig.NATIVE_DRAGON_SAVED_STATE.get() ? 200 : dragonDeathTime;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveSittingDamage(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_DRAGON_SAVED_STATE.get()) {
            tag.putFloat("sitting_damage_received", this.sittingDamageReceived);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readSittingDamage(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_DRAGON_SAVED_STATE.get()) {
            this.sittingDamageReceived = tag.getFloat("sitting_damage_received");
        }
    }
}
