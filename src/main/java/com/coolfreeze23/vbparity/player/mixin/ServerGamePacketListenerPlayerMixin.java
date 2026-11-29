package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Server packet handling as in the current game.
 * <ul>
 *   <li>VP-MV07 (c): no "moved wrongly" rubber-band while the player is in the post-impulse grace time (wind charge 40,
 *   mace 40, lunge 10 ticks).</li>
 *   <li>VP-DM06: a melee attack is accepted up to {@code range + 3.0} inclusive (1.21.1: {@code < range + 1.0}); use and
 *   interact keep 1.0.</li>
 *   <li>VP-IC05: a burst of 74 creative drops (TickThrottler(20, 1480)) instead of 10.</li>
 * </ul>
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerPlayerMixin {
    @Shadow
    public ServerPlayer player;

    @WrapOperation(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayerGameMode;isCreative()Z"))
    private boolean vbp$graceSkipsMovedWrongly(ServerPlayerGameMode mode, Operation<Boolean> original) {
        boolean creative = original.call(mode);
        return creative || ParityConfig.NATIVE_PLAYER_IMPULSE_CONTEXT.get() && ((PlayerImpulseAccessor) this.player).vbp$graceTime() > 0;
    }

    @WrapOperation(method = "handleInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;canInteractWithEntity(Lnet/minecraft/world/phys/AABB;D)Z"))
    private boolean vbp$attackReach(ServerPlayer player, AABB box, double distance, Operation<Boolean> original, @Local(argsOnly = true) ServerboundInteractPacket packet) {
        if (ParityConfig.NATIVE_ATTACK_REACH.get() && vbp$isAttack(packet)) {
            double reach = player.entityInteractionRange() + 3.0;
            return box.distanceToSqr(player.getEyePosition()) <= reach * reach;
        }
        return original.call(player, box, distance);
    }

    private static boolean vbp$isAttack(ServerboundInteractPacket packet) {
        boolean[] attack = {false};
        packet.dispatch(new ServerboundInteractPacket.Handler() {
            @Override
            public void onInteraction(net.minecraft.world.InteractionHand hand) {
            }

            @Override
            public void onInteraction(net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.Vec3 pos) {
            }

            @Override
            public void onAttack() {
                attack[0] = true;
            }
        });
        return attack[0];
    }

    @ModifyConstant(method = "handleSetCreativeModeSlot", constant = @Constant(intValue = 200))
    private int vbp$creativeDropBurst(int limit) {
        return ParityConfig.NATIVE_CREATIVE_DROP.get() ? 1480 : limit;
    }
}
