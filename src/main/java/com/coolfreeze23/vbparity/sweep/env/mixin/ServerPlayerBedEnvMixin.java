package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.BedRule;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvBeds;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native ServerPlayer bed rules ({@code gameplay/bed_rule} at the bed, {@code gameplay/respawn_anchor_works} at the
 * anchor). Sleeping (inside NeoForge's wrapped vanilla check, so CanPlayerSleepEvent still runs): refused only when the
 * rule allows neither sleeping nor setting spawn (1.21.1: the dimension is not natural), spawn set only when the rule
 * allows it, then refused when it cannot sleep (WHEN_DARK = 1.21.1's night). Respawning: a bed or an anchor works by the
 * rule at its block. 1.21.1's problems are an enum, see {@link EnvBeds#asProblem}.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerBedEnvMixin {
    @WrapOperation(method = "lambda$startSleepInBed$13", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;natural()Z"))
    private boolean vbparity$sleepOrSpawnAllowed(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        BedRule rule = EnvBeds.rule(self.level(), pos);
        if (rule == null) {
            return original.call(type);
        }
        boolean allowed = rule.canSleep(self.level()) || rule.canSetSpawn(self.level());
        if (!allowed) {
            // The 1.21.1 branch returns NOT_POSSIBLE_HERE, which has no message; native shows the rule's message.
            rule.errorMessage().ifPresent(message -> self.displayClientMessage(message, true));
        }
        return allowed;
    }

    @WrapOperation(method = "lambda$startSleepInBed$13", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;setRespawnPosition(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZZ)V"))
    private void vbparity$setSpawnIfAllowed(ServerPlayer self, ResourceKey<Level> dimension, BlockPos at, float yaw, boolean forced, boolean message,
                                            Operation<Void> original, @Local(argsOnly = true) BlockPos pos) {
        BedRule rule = EnvBeds.rule(self.level(), pos);
        if (rule == null || rule.canSetSpawn(self.level())) {
            original.call(self, dimension, at, yaw, forced, message);
        }
    }

    @WrapOperation(method = "lambda$startSleepInBed$13", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isDay()Z"))
    private boolean vbparity$cannotSleep(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        BedRule rule = EnvBeds.rule(level, pos);
        return rule == null ? original.call(level) : !rule.canSleep(level);
    }

    /** The "can't sleep" problem is the rule's own (NOT_POSSIBLE_NOW carries the vanilla no-sleep message). */
    @ModifyExpressionValue(method = "lambda$startSleepInBed$13", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/player/Player$BedSleepingProblem;NOT_POSSIBLE_NOW:Lnet/minecraft/world/entity/player/Player$BedSleepingProblem;"))
    private Player.BedSleepingProblem vbparity$ruleProblem(Player.BedSleepingProblem problem, @Local(argsOnly = true) BlockPos pos) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        BedRule rule = EnvBeds.rule(self.level(), pos);
        return rule == null ? problem : EnvBeds.asProblem(rule, self);
    }

    @WrapOperation(method = "findRespawnAndUseSpawnBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BedBlock;canSetSpawn(Lnet/minecraft/world/level/Level;)Z"))
    private static boolean vbparity$bedRespawn(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        BedRule rule = EnvBeds.rule(level, pos);
        return rule == null ? original.call(level) : rule.canSetSpawn(level);
    }

    @WrapOperation(method = "findRespawnAndUseSpawnBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/RespawnAnchorBlock;canSetSpawn(Lnet/minecraft/world/level/Level;)Z"))
    private static boolean vbparity$anchorRespawn(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(level) : system.getValue(EnvAttributes.RESPAWN_ANCHOR_WORKS, pos);
    }
}
