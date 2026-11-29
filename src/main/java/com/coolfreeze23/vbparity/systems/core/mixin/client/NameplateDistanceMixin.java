package com.coolfreeze23.vbparity.systems.core.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeAttributes;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-19: native name tags show within {@code name_tag_distance} (default 64). NeoForge's own
 * {@code neoforge:nametag_distance} still wins when a mod or command changed it from its default.
 */
@Mixin(value = ClientHooks.class, remap = false)
public abstract class NameplateDistanceMixin {
    @Inject(method = "isNameplateInRenderDistance", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeNameTagDistance(Entity entity, double squareDistance, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof LivingEntity living) || !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_ATTRIBUTES)) {
            return;
        }
        Holder<Attribute> holder = NativeAttributes.nameTagDistance();
        AttributeInstance instance = holder == null ? null : living.getAttribute(holder);
        AttributeInstance neo = living.getAttribute(NeoForgeMod.NAMETAG_DISTANCE);
        if (instance == null || neo != null && neo.getValue() != 64.0) {
            return;
        }
        double distance = instance.getValue();
        cir.setReturnValue(!(squareDistance > distance * distance));
    }
}
