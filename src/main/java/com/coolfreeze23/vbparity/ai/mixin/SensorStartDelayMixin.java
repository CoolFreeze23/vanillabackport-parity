package com.coolfreeze23.vbparity.ai.mixin;

import com.coolfreeze23.vbparity.ai.AiParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.Tadpole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * AI-GHS-D5 / AI-MNT-D4 / AI-CRK-D4 / AI-CPG-D1 / AI-VAR-D4 (happy ghast): native Brain draws each sensor's start
 * delay as body.getRandom().nextInt(scanRate), in sensor order, whenever a brain is built (construction and load).
 * 1.21.1 draws it from a static random. For the mobs VB adds the delays now come from the mob's own random, and for
 * frogs and tadpoles too (AI-VAR-D4, switch native_frog_sensor_delay), and the vanilla brain mobs of HOS-P01 (switch
 * native_brain_follow_range).
 */
@Mixin(LivingEntity.class)
public abstract class SensorStartDelayMixin {
    @WrapOperation(method = {"<init>", "readAdditionalSaveData"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;makeBrain(Lcom/mojang/serialization/Dynamic;)Lnet/minecraft/world/entity/ai/Brain;"))
    private Brain<?> vbp$entityRandomDelay(LivingEntity self, Dynamic<?> dynamic, Operation<Brain<?>> original) {
        Brain<?> brain = original.call(self, dynamic);
        if (brain != null && (AiParity.isVbAdded(self) || vbp$nativeFrog(self) || com.coolfreeze23.vbparity.undead.UndeadParity.nativeBrainRange(self)
            || vbp$nativeVanillaBrain(self))) {
            for (Sensor<?> sensor : ((BrainAccessor) brain).vbp$sensors().values()) {
                SensorAccessor access = (SensorAccessor) sensor;
                access.vbp$setTimeToTick(self.getRandom().nextInt(access.vbp$scanRate()));
            }
        }
        return brain;
    }

    /** RES-ENT-S01: the remaining vanilla brain mobs (switch native_sensor_start_delay). */
    @Unique
    private static boolean vbp$nativeVanillaBrain(LivingEntity self) {
        return (self instanceof net.minecraft.world.entity.animal.allay.Allay || self instanceof net.minecraft.world.entity.animal.armadillo.Armadillo
            || self instanceof net.minecraft.world.entity.animal.axolotl.Axolotl || self instanceof net.minecraft.world.entity.animal.camel.Camel
            || self instanceof net.minecraft.world.entity.animal.goat.Goat || self instanceof net.minecraft.world.entity.animal.sniffer.Sniffer
            || self instanceof net.minecraft.world.entity.npc.Villager)
            && ParityConfig.on(ParityConfig.NATIVE_SENSOR_START_DELAY);
    }

    @Unique
    private static boolean vbp$nativeFrog(LivingEntity self) {
        return (self instanceof Frog || self instanceof Tadpole) && ParityConfig.NATIVE_FROG_SENSOR_DELAY.get();
    }
}
