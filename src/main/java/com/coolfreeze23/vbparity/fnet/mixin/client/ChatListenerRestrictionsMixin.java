package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.client.ChatRestrictions;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.GameProfile;
import java.time.Instant;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-06: native ChatListener. Player messages and system messages the player cannot receive are dropped,
 * player lines are marked as player lines, and the delayed-message queue waits while the game is paused.
 */
@Mixin(ChatListener.class)
public abstract class ChatListenerRestrictionsMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private long messageDelay;
    @Shadow
    private long previousMessageTime;

    @Shadow
    public abstract long queueSize();

    @Shadow
    public abstract void acceptNextDelayedMessage();

    /** Native showMessageToPlayer: refused when player messages cannot be received (still marked processed). */
    @WrapMethod(method = "showMessageToPlayer")
    private boolean vbp$playerLine(ChatType.Bound type, PlayerChatMessage message, Component content, GameProfile profile,
                                   boolean secureOnly, Instant timestamp, Operation<Boolean> original) {
        if (ChatRestrictions.on() && !ChatRestrictions.abilities().receivePlayerMessages()) {
            return false;
        }
        return ChatRestrictions.withSource(ChatRestrictions.PLAYER, () -> original.call(type, message, content, profile, secureOnly, timestamp));
    }

    @ModifyArg(method = {"handleChatMessageError", "handleDisguisedChatMessage"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handleMessage(Lnet/minecraft/network/chat/MessageSignature;Ljava/util/function/BooleanSupplier;)V"),
        index = 1)
    private BooleanSupplier vbp$playerHandler(BooleanSupplier handler) {
        return ChatRestrictions.playerMessage(handler);
    }

    /** Native handleSystemMessage: dropped when system messages cannot be received (the action bar is not chat). */
    @Inject(method = "handleSystemMessage", at = @At("HEAD"), cancellable = true)
    private void vbp$systemLine(Component message, boolean overlay, CallbackInfo ci) {
        if (!overlay && ChatRestrictions.on() && !ChatRestrictions.abilities().receiveSystemMessages()) {
            ci.cancel();
        }
    }

    /** Native tick: paused, the delay timer is held; with no delay a waiting queue is let through. */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vbp$pausedQueue(CallbackInfo ci) {
        if (!ChatRestrictions.on()) {
            return;
        }
        if (this.minecraft.isPaused()) {
            if (this.messageDelay > 0L) {
                this.previousMessageTime += 50L;
            }
            ci.cancel();
        } else if (this.messageDelay == 0L && this.queueSize() > 0L) {
            while (this.queueSize() > 0L) {
                this.acceptNextDelayedMessage();
            }
            ci.cancel();
        }
    }

    /** Native setMessageDelay: turning the delay off flushes the queue only while the game runs. */
    @Inject(method = "setMessageDelay", at = @At("HEAD"), cancellable = true)
    private void vbp$noFlushWhilePaused(double seconds, CallbackInfo ci) {
        long delay = (long) (seconds * 1000.0);
        if (ChatRestrictions.on() && delay == 0L && this.messageDelay > 0L && this.minecraft.isPaused()) {
            this.messageDelay = delay;
            ci.cancel();
        }
    }
}
