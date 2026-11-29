package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.ClientLoaded;
import com.coolfreeze23.vbparity.systems.core.NativeRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCommandMinecartPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.BaseCommandBlock;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-09: command block edits always save; they only take effect while {@code command_blocks_work} is on, with the
 * native reply. SYS-11: {@code player_movement_check}. SYS-13 (a): the client-loaded state and the packets native ignores
 * until the client has loaded.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerSystemsMixin implements ClientLoaded.State {
    @Shadow
    public ServerPlayer player;

    @Unique
    private boolean vbp$waitingForRespawn;
    @Unique
    private int vbp$clientLoadedTimeoutTimer;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$startClientLoadTimer(MinecraftServer server, Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        this.vbp$clientLoadedTimeoutTimer = player instanceof FakePlayer ? 0 : ClientLoaded.TIMEOUT;
    }

    @Override
    public boolean vbp$hasClientLoaded() {
        return !this.vbp$waitingForRespawn && this.vbp$clientLoadedTimeoutTimer <= 0;
    }

    @Override
    public void vbp$tickClientLoadTimeout() {
        if (this.vbp$clientLoadedTimeoutTimer > 0) {
            this.vbp$clientLoadedTimeoutTimer--;
        }
    }

    @Override
    public void vbp$markClientLoaded() {
        this.vbp$clientLoadedTimeoutTimer = 0;
    }

    @Override
    public void vbp$markClientUnloadedAfterDeath() {
        this.vbp$waitingForRespawn = true;
    }

    @Override
    public void vbp$restartClientLoadTimerAfterRespawn() {
        this.vbp$waitingForRespawn = false;
        this.vbp$clientLoadedTimeoutTimer = ClientLoaded.TIMEOUT;
    }

    @Unique
    private boolean vbp$loaded() {
        return ClientLoaded.hasClientLoaded((ServerGamePacketListenerImpl) (Object) this);
    }

    // ---- SYS-09 command blocks ----

    @WrapOperation(method = {"handleSetCommandBlock", "handleSetCommandMinecart"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/MinecraftServer;isCommandBlockEnabled()Z"))
    private boolean vbp$editWhileDisabled(MinecraftServer server, Operation<Boolean> original) {
        return com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_COMMAND_BLOCKS_GAMERULE) || original.call(server);
    }

    @WrapWithCondition(method = {"handleSetCommandBlock", "handleSetCommandMinecart"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/BaseCommandBlock;onUpdated()V"))
    private boolean vbp$updateOnlyWhileEnabled(BaseCommandBlock block) {
        return !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_COMMAND_BLOCKS_GAMERULE) || NativeRules.commandBlocksWork(this.player.server);
    }

    @ModifyArg(method = {"handleSetCommandBlock", "handleSetCommandMinecart"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"),
        index = 0)
    private String vbp$disabledReply(String key) {
        if ("advMode.setCommand.success".equals(key) && com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_COMMAND_BLOCKS_GAMERULE)
            && !NativeRules.commandBlocksWork(this.player.server)) {
            return "advMode.setCommand.disabled";
        }
        return key;
    }

    /** Native minecart edit replies only for a non-empty command. */
    @WrapWithCondition(method = "handleSetCommandMinecart", at = @At(value = "INVOKE", ordinal = 2,
        target = "Lnet/minecraft/server/level/ServerPlayer;sendSystemMessage(Lnet/minecraft/network/chat/Component;)V"))
    private boolean vbp$minecartReplyOnlyForCommand(ServerPlayer target, Component message, @Local(argsOnly = true) ServerboundSetCommandMinecartPacket packet) {
        return !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_COMMAND_BLOCKS_GAMERULE) || !StringUtil.isNullOrEmpty(packet.getCommand());
    }

    // ---- SYS-11 player_movement_check ----

    /** {@code !isChangingDimension() && (...)}: with the rule off the moved-too-quickly test is skipped for every packet. */
    @ModifyExpressionValue(method = "handleMovePlayer", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/server/level/ServerPlayer;isChangingDimension()Z"))
    private boolean vbp$movementCheckRule(boolean changing) {
        return changing || !NativeRules.playerMovementCheck(this.player.level().getGameRules());
    }

    // ---- SYS-13 (a) packets ignored until loaded ----

    @WrapOperation(method = "handleMovePlayer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;updateAwaitingTeleport()Z"))
    private boolean vbp$moveOnlyWhenLoaded(ServerGamePacketListenerImpl self, Operation<Boolean> original) {
        // Native: if (hasClientLoaded()) { ... if (updateAwaitingTeleport()) return; ... }
        return !this.vbp$loaded() || original.call(self);
    }

    @WrapOperation(method = "handleMoveVehicle", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;updateAwaitingTeleport()Z"))
    private boolean vbp$vehicleOnlyWhenLoaded(ServerGamePacketListenerImpl self, Operation<Boolean> original) {
        // Native: !updateAwaitingTeleport() && hasClientLoaded()
        return original.call(self) || !this.vbp$loaded();
    }

    @WrapWithCondition(method = "handlePlayerInput", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;setPlayerInput(FFZZ)V"))
    private boolean vbp$inputOnlyWhenLoaded(ServerPlayer target, float xxa, float zza, boolean jumping, boolean sneaking) {
        return this.vbp$loaded();
    }

    @Inject(method = {"handlePlayerAction", "handleUseItemOn", "handleUseItem", "handlePlayerCommand", "handleInteract", "handleTeleportToEntityPacket"},
        at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"),
        cancellable = true)
    private void vbp$ignoreUntilLoaded(CallbackInfo ci) {
        if (!this.vbp$loaded()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleClientCommand", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/server/players/PlayerList;respawn(Lnet/minecraft/server/level/ServerPlayer;ZLnet/minecraft/world/entity/Entity$RemovalReason;)Lnet/minecraft/server/level/ServerPlayer;"))
    private void vbp$restartAfterRespawn(CallbackInfo ci) {
        this.vbp$restartClientLoadTimerAfterRespawn();
    }
}
