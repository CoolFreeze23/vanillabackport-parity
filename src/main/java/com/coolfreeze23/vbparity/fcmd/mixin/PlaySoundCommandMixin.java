package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.commands.PlaySoundCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-SERVER-07. Native {@code PlaySoundCommand.playSound}: only targets in the source's level hear the sound, and the
 * feedback counts and names only the players it was played for.
 */
@Mixin(PlaySoundCommand.class)
public abstract class PlaySoundCommandMixin {
    @Shadow
    @Final
    private static SimpleCommandExceptionType ERROR_TOO_FAR;

    @Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
    private static void vbp$sameDimension(CommandSourceStack source, Collection<ServerPlayer> targets, ResourceLocation sound, SoundSource category,
                                          Vec3 pos, float volume, float pitch, float minVolume, CallbackInfoReturnable<Integer> cir)
        throws CommandSyntaxException {
        if (!ParityConfig.on(ParityConfig.NATIVE_PLAYSOUND_DIMENSION)) {
            return;
        }
        Holder<SoundEvent> holder = Holder.direct(SoundEvent.createVariableRangeEvent(sound));
        double maxDistSqr = Mth.square(holder.value().getRange(volume));
        ServerLevel level = source.getLevel();
        long seed = level.getRandom().nextLong();
        List<ServerPlayer> playedFor = new ArrayList<>();
        for (ServerPlayer player : targets) {
            if (player.level() != level) {
                continue;
            }
            double dx = pos.x - player.getX();
            double dy = pos.y - player.getY();
            double dz = pos.z - player.getZ();
            double distSqr = dx * dx + dy * dy + dz * dz;
            Vec3 localPos = pos;
            float localVolume = volume;
            if (distSqr > maxDistSqr) {
                if (minVolume <= 0.0F) {
                    continue;
                }
                double distance = Math.sqrt(distSqr);
                localPos = new Vec3(player.getX() + dx / distance * 2.0, player.getY() + dy / distance * 2.0, player.getZ() + dz / distance * 2.0);
                localVolume = minVolume;
            }
            player.connection.send(new ClientboundSoundPacket(holder, category, localPos.x(), localPos.y(), localPos.z(), localVolume, pitch, seed));
            playedFor.add(player);
        }
        int count = playedFor.size();
        if (count == 0) {
            throw ERROR_TOO_FAR.create();
        }
        if (count == 1) {
            Component name = playedFor.get(0).getDisplayName();
            source.sendSuccess(() -> Component.translatable("commands.playsound.success.single", Component.translationArg(sound), name), true);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.playsound.success.multiple", Component.translationArg(sound), count), true);
        }
        cir.setReturnValue(count);
    }
}
