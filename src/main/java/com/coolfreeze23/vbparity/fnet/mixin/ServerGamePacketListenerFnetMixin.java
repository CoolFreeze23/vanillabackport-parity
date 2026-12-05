package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.fnet.BuildMessages;
import com.coolfreeze23.vbparity.fnet.MoveChecks;
import com.coolfreeze23.vbparity.fnet.SpamThrottle;
import com.coolfreeze23.vbparity.fnet.TabHats;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.ClientLoaded;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Server packet handling of the final network round, each part behind its own switch:
 * <ul>
 *   <li>FIN-SERVER-29: a hardcore respawn leaves {@code spectatorsGenerateChunks} alone.</li>
 *   <li>FIN-SERVER-30: separate chat and command spam counters ({@link SpamThrottle}).</li>
 *   <li>FIN-SERVER-31: movement and key input count as activity; no idle kick during the end credits.</li>
 *   <li>FIN-SERVER-32: spawn-protection and build-limit action-bar messages for block use ({@link BuildMessages}).</li>
 *   <li>FIN-SERVER-33: native move checks ({@link MoveChecks}) for players and vehicles, and the head turn applied while
 *   a teleport is pending.</li>
 *   <li>FIN-SERVER-34: hat-layer changes are broadcast to clients with this mod ({@link TabHats}).</li>
 *   <li>FIN-SERVER-36: commands are not refused for a player whose chat is Hidden.</li>
 *   <li>FIN-SERVER-37: book edits over the native limits disconnect the sender.</li>
 * </ul>
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerFnetMixin implements SpamThrottle.Counters {
    @Shadow
    public ServerPlayer player;

    @Unique
    private int vbp$chatSpamCount;
    @Unique
    private int vbp$commandSpamCount;
    @Unique
    private boolean vbp$chatSpamCaller;
    @Unique
    private boolean vbp$commandInput;
    @Unique
    private boolean vbp$hatShown;
    @Unique
    @Nullable
    private AABB vbp$vehicleOldBox;
    @Unique
    private boolean vbp$vehicleMovedWrongly;

    @Shadow
    private static boolean wasBlockPlacementAttempt(ServerPlayer player, ItemStack stack) {
        throw new AssertionError();
    }

    @Unique
    private ServerGamePacketListenerImpl vbp$self() {
        return (ServerGamePacketListenerImpl) (Object) this;
    }

    // ---- FIN-SERVER-29 ----

    @WrapWithCondition(method = "handleClientCommand", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/GameRules$BooleanValue;set(ZLnet/minecraft/server/MinecraftServer;)V"))
    private boolean vbp$keepSpectatorChunkRule(GameRules.BooleanValue rule, boolean value, MinecraftServer server) {
        return !ParityConfig.on(ParityConfig.NATIVE_HARDCORE_SPECTATOR_RULE);
    }

    // ---- FIN-SERVER-30 ----

    @Override
    public int vbp$chatSpamCount() {
        return this.vbp$chatSpamCount;
    }

    @Override
    public int vbp$commandSpamCount() {
        return this.vbp$commandSpamCount;
    }

    @WrapOperation(method = "broadcastChatMessage", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;detectRateSpam()V"))
    private void vbp$chatSpamCaller(ServerGamePacketListenerImpl self, Operation<Void> original) {
        boolean previous = this.vbp$chatSpamCaller;
        this.vbp$chatSpamCaller = true;
        try {
            original.call(self);
        } finally {
            this.vbp$chatSpamCaller = previous;
        }
    }

    @Inject(method = "detectRateSpam", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSpamThrottle(CallbackInfo ci) {
        if (!SpamThrottle.on()) {
            return;
        }
        ci.cancel();
        boolean chat = this.vbp$chatSpamCaller;
        int count;
        if (chat) {
            count = this.vbp$chatSpamCount += SpamThrottle.INCREMENT_STEP;
        } else {
            count = this.vbp$commandSpamCount += SpamThrottle.INCREMENT_STEP;
        }
        MinecraftServer server = this.player.server;
        int threshold = SpamThrottle.INCREMENT_STEP * SpamThrottle.thresholdSeconds(server, chat);
        if (!SpamThrottle.isUnderThreshold(count, threshold)
            && !server.getPlayerList().isOp(this.player.getGameProfile())
            && !server.isSingleplayerOwner(this.player.getGameProfile())) {
            this.vbp$self().disconnect(Component.translatable("disconnect.spam"));
        }
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;keepConnectionAlive()V"))
    private void vbp$tickSpamThrottles(CallbackInfo ci) {
        if (this.vbp$chatSpamCount > 0) {
            this.vbp$chatSpamCount--;
        }
        if (this.vbp$commandSpamCount > 0) {
            this.vbp$commandSpamCount--;
        }
    }

    // ---- FIN-SERVER-31 ----

    /** Native handlePlayerKnownMovement: any real movement resets the idle timer (players and vehicles). */
    @WrapOperation(method = {"handleMovePlayer", "handleMoveVehicle"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;setKnownMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void vbp$movementIsActivity(ServerPlayer target, Vec3 movement, Operation<Void> original) {
        if (ParityConfig.on(ParityConfig.NATIVE_IDLE_ACTIVITY) && movement.lengthSqr() > 1.0E-5F) {
            target.resetLastActionTime();
        }
        original.call(target, movement);
    }

    /** Native handlePlayerInput: key input of a loaded client resets the idle timer. */
    @Inject(method = "handlePlayerInput", at = @At("TAIL"))
    private void vbp$inputIsActivity(CallbackInfo ci) {
        if (ParityConfig.on(ParityConfig.NATIVE_IDLE_ACTIVITY) && ClientLoaded.hasClientLoaded(this.vbp$self())) {
            this.player.resetLastActionTime();
        }
    }

    /** Native tick: a player in the end credits ({@code wonGame}) is never kicked as idle. */
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getPlayerIdleTimeout()I"))
    private int vbp$noIdleKickInCredits(int timeout) {
        return ParityConfig.on(ParityConfig.NATIVE_IDLE_ACTIVITY) && this.player.wonGame ? 0 : timeout;
    }

    // ---- FIN-SERVER-32 ----

    /**
     * Native handleUseItemOn: below the world, under spawn protection, or refused for another reason (outside the world
     * border) the player gets the native action-bar message.
     */
    @WrapOperation(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;mayInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean vbp$buildMessages(ServerLevel level, Player target, BlockPos pos, Operation<Boolean> original) {
        if (!BuildMessages.on()) {
            return original.call(level, target, pos);
        }
        if (pos.getY() < level.getMinBuildHeight()) {
            BuildMessages.sendBuildLimit(this.player, false, level.getMinBuildHeight());
            return false;
        }
        if (this.player.server.isUnderSpawnProtection(level, pos, this.player)) {
            BuildMessages.sendSpawnProtection(this.player, pos);
            return false;
        }
        boolean allowed = original.call(level, target, pos);
        if (!allowed) {
            BuildMessages.sendBuildLimit(this.player, true, level.getMaxBuildHeight() - 1);
        }
        return allowed;
    }

    /** The same messages while a teleport is pending (native checks them before the pending-teleport test). */
    @ModifyExpressionValue(method = "handleUseItemOn", at = @At(value = "FIELD",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;awaitingPositionFromClient:Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$buildMessagesWhileTeleporting(Vec3 awaiting, @Local(argsOnly = true) net.minecraft.network.protocol.game.ServerboundUseItemOnPacket packet) {
        if (awaiting != null && BuildMessages.on()) {
            BlockPos pos = packet.getHitResult().getBlockPos();
            ServerLevel level = this.player.serverLevel();
            if (pos.getY() < level.getMinBuildHeight()) {
                BuildMessages.sendBuildLimit(this.player, false, level.getMinBuildHeight());
            } else if (this.player.server.isUnderSpawnProtection(level, pos, this.player)) {
                BuildMessages.sendSpawnProtection(this.player, pos);
            } else {
                BuildMessages.sendBuildLimit(this.player, true, level.getMaxBuildHeight() - 1);
            }
        }
        return awaiting;
    }

    /** Native: a failed placement against the underside of the bottom layer shows the minimum height. */
    @WrapOperation(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayerGameMode;useItemOn(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult vbp$tooLowMessage(ServerPlayerGameMode gameMode, ServerPlayer target, Level level, ItemStack stack,
                                                InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> original) {
        InteractionResult result = original.call(gameMode, target, level, stack, hand, hit);
        if (BuildMessages.on() && !result.consumesAction() && hit.getDirection() == Direction.DOWN
            && hit.getBlockPos().getY() <= level.getMinBuildHeight() && wasBlockPlacementAttempt(target, stack)) {
            BuildMessages.sendBuildLimit(target, false, level.getMinBuildHeight());
        }
        return result;
    }

    // ---- FIN-SERVER-33 ----

    /** (b) Players: native isEntityCollidingWithAnythingNew (block shapes at the pre-move height, no border shape). */
    @Inject(method = "isPlayerCollidingWithAnythingNew", at = @At("HEAD"), cancellable = true)
    private void vbp$nativePlayerCollision(LevelReader level, AABB box, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (MoveChecks.on()) {
            cir.setReturnValue(MoveChecks.collidingWithAnythingNew(level, this.player, box, x, y, z));
        }
    }

    /** (a) The old vehicle box; the 1.21.1 "old position was free" gate is dropped (native decides below). */
    @WrapOperation(method = "handleMoveVehicle", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/server/level/ServerLevel;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean vbp$vehicleOldBox(ServerLevel level, Entity vehicle, AABB box, Operation<Boolean> original) {
        this.vbp$vehicleOldBox = vehicle.getBoundingBox();
        this.vbp$vehicleMovedWrongly = false;
        boolean free = original.call(level, vehicle, box);
        return MoveChecks.on() || free;
    }

    /** (a) The 1.21.1 "moved wrongly" flag is replaced by the native rule below. */
    @ModifyConstant(method = "handleMoveVehicle", constant = @Constant(doubleValue = 0.0625, ordinal = 1))
    private double vbp$vehicleWronglyLimit(double limit) {
        return MoveChecks.on() ? Double.POSITIVE_INFINITY : limit;
    }

    /** (a) Native "moved wrongly" test, made where the replayed move ended (just before the vehicle is put on the target). */
    @WrapOperation(method = "handleMoveVehicle", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/entity/Entity;absMoveTo(DDDFF)V"))
    private void vbp$vehicleMovedWrongly(Entity vehicle, double x, double y, double z, float yRot, float xRot, Operation<Void> original) {
        if (MoveChecks.on()) {
            double dx = x - vehicle.getX();
            double dz = z - vehicle.getZ();
            // native keeps the (always true) "yDist > -0.5 || yDist < 0.5" reset of the vertical part
            double moved = dx * dx + dz * dz;
            this.vbp$vehicleMovedWrongly = moved > 0.0625;
            if (this.vbp$vehicleMovedWrongly) {
                com.coolfreeze23.vbparity.VBParity.LOG.warn("{} (vehicle of {}) moved wrongly! {}", vehicle.getName().getString(), this.player.getName().getString(), Math.sqrt(moved));
            }
        }
        original.call(vehicle, x, y, z, yRot, xRot);
    }

    /**
     * (a) Native rejection: moved wrongly while the old box was free, or any new collision. Returned as the 1.21.1
     * "new position is free" flag, which with the gate above alone decides the revert.
     */
    @WrapOperation(method = "handleMoveVehicle", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/server/level/ServerLevel;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean vbp$nativeVehicleRejection(ServerLevel level, Entity vehicle, AABB box, Operation<Boolean> original) {
        AABB oldBox = this.vbp$vehicleOldBox;
        if (!MoveChecks.on() || oldBox == null) {
            return original.call(level, vehicle, box);
        }
        boolean reject = this.vbp$vehicleMovedWrongly && level.noCollision(vehicle, oldBox)
            || MoveChecks.collidingWithAnythingNew(level, vehicle, oldBox, vehicle.getX(), vehicle.getY(), vehicle.getZ());
        this.vbp$vehicleOldBox = null;
        return !reject;
    }

    /** (c) Native applies the packet's rotation while a teleport is still unconfirmed. */
    @WrapOperation(method = "handleMovePlayer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;updateAwaitingTeleport()Z"))
    private boolean vbp$rotateWhileTeleporting(ServerGamePacketListenerImpl self, Operation<Boolean> original,
                                               @Local(argsOnly = true) ServerboundMovePlayerPacket packet) {
        boolean awaiting = original.call(self);
        if (awaiting && MoveChecks.on() && ClientLoaded.hasClientLoaded(self)) {
            float yRot = Mth.wrapDegrees(packet.getYRot(this.player.getYRot()));
            float xRot = Mth.wrapDegrees(packet.getXRot(this.player.getXRot()));
            this.player.absRotateTo(yRot, xRot);
        }
        return awaiting;
    }

    // ---- FIN-SERVER-34 ----

    @Inject(method = "handleClientInformation", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;updateOptions(Lnet/minecraft/server/level/ClientInformation;)V"))
    private void vbp$hatBefore(ServerboundClientInformationPacket packet, CallbackInfo ci) {
        this.vbp$hatShown = this.player.isModelPartShown(PlayerModelPart.HAT);
    }

    @Inject(method = "handleClientInformation", at = @At("TAIL"))
    private void vbp$hatAfter(ServerboundClientInformationPacket packet, CallbackInfo ci) {
        if (this.player.isModelPartShown(PlayerModelPart.HAT) != this.vbp$hatShown) {
            TabHats.broadcast(this.player);
        }
    }

    // ---- FIN-SERVER-36 ----

    @WrapOperation(method = {"handleChatCommand", "handleSignedChatCommand"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;tryHandleChat(Ljava/lang/String;Ljava/lang/Runnable;)V"))
    private void vbp$commandInput(ServerGamePacketListenerImpl self, String message, Runnable handler, Operation<Void> original) {
        boolean previous = this.vbp$commandInput;
        this.vbp$commandInput = true;
        try {
            original.call(self, message, handler);
        } finally {
            this.vbp$commandInput = previous;
        }
    }

    @ModifyExpressionValue(method = "tryHandleChat", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;getChatVisibility()Lnet/minecraft/world/entity/player/ChatVisiblity;"))
    private ChatVisiblity vbp$commandsIgnoreHiddenChat(ChatVisiblity visibility) {
        return this.vbp$commandInput && ParityConfig.on(ParityConfig.NATIVE_COMMANDS_WITH_HIDDEN_CHAT) ? ChatVisiblity.FULL : visibility;
    }

    // ---- FIN-SERVER-37 ----

    @Inject(method = "handleEditBook", at = @At("HEAD"), cancellable = true)
    private void vbp$bookPacketLimits(ServerboundEditBookPacket packet, CallbackInfo ci) {
        if (!ParityConfig.on(ParityConfig.NATIVE_BOOK_PACKET_LIMITS)) {
            return;
        }
        boolean invalid = packet.pages().size() > 100 || packet.title().map(title -> title.length() > 32).orElse(false);
        for (String page : packet.pages()) {
            invalid |= page.length() > 1024;
        }
        if (invalid) {
            this.vbp$self().disconnect(Component.translatable("multiplayer.disconnect.invalid_packet"));
            ci.cancel();
        }
    }
}
