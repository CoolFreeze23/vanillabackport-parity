package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.LClient;
import com.coolfreeze23.vbparity.lclient.client.NativeArmPose;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native 26.2 AvatarRenderer for the player:
 * <ul>
 * <li>third-person arm pose in native order (switch native_mob_models). Runs after VB's spear pose, which gave SPEAR over
 * every use pose and needed the stab swing to be in the same arm; native checks the use poses first and takes any
 * swing;</li>
 * <li>the first-person arm is drawn with the translucent entity render type, as native (switch native_hand_animation);
 * 1.21.1 used the solid one.</li>
 * </ul>
 */
@Mixin(value = PlayerRenderer.class, priority = 1100)
public abstract class PlayerRendererArmPoseMixin {
    @ModifyReturnValue(method = "getArmPose", at = @At("RETURN"))
    private static HumanoidModel.ArmPose vbp$nativeArmPose(HumanoidModel.ArmPose original, AbstractClientPlayer player, InteractionHand hand) {
        return LClient.mobModels() ? NativeArmPose.forHand(player, hand) : original;
    }

    @WrapOperation(method = "renderHand",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;entitySolid(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType vbp$translucentArm(ResourceLocation texture, Operation<RenderType> original) {
        return LClient.hand() ? RenderType.entityTranslucent(texture) : original.call(texture);
    }
}
