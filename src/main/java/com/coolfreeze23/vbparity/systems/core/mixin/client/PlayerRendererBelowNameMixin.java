package com.coolfreeze23.vbparity.systems.core.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeAttributes;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** SYS-19: the below-name score shows within {@code below_name_distance} (default 10, i.e. the 1.21.1 100 squared). */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererBelowNameMixin {
    @ModifyConstant(method = "renderNameTag(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V",
        constant = @Constant(doubleValue = 100.0))
    private double vbp$belowNameDistance(double squared, @Local(argsOnly = true) AbstractClientPlayer player) {
        if (!com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_ATTRIBUTES)) {
            return squared;
        }
        Holder<Attribute> holder = NativeAttributes.belowNameDistance();
        AttributeInstance instance = holder == null ? null : player.getAttribute(holder);
        if (instance == null) {
            return squared;
        }
        double distance = instance.getValue();
        return distance * distance;
    }
}
