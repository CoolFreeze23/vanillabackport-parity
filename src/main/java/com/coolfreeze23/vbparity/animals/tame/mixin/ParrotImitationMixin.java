package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-TN-03: on NeoForge the imitation sound comes from the parrot_imitations data map, so the mobs VB and the add-on
 * add to MOB_SOUND_MAP (creaking, parched, camel husk, zombie nautilus, zombie horse) fell back to the plain squawk.
 * Natively they play their own imitation; a happy ghast is imitated silently (SoundEvents.EMPTY).
 */
@Mixin(Parrot.class)
public abstract class ParrotImitationMixin {
    @Shadow
    @Final
    static Map<EntityType<?>, SoundEvent> MOB_SOUND_MAP;

    @Inject(method = "getImitatedSound", at = @At("HEAD"), cancellable = true)
    private static void vbp$ownImitation(EntityType<?> type, CallbackInfoReturnable<SoundEvent> cir) {
        if (!ParityConfig.NATIVE_PARROT_IMITATIONS.get()) {
            return;
        }
        if (type == ModEntityTypes.HAPPY_GHAST.get()) {
            cir.setReturnValue(null);
        } else if (type.builtInRegistryHolder().getData(NeoForgeDataMaps.PARROT_IMITATIONS) == null && MOB_SOUND_MAP.get(type) != null) {
            cir.setReturnValue(MOB_SOUND_MAP.get(type));
        }
    }

    /** The silent happy-ghast imitation: the pitch is still drawn (as native), nothing is played. */
    @WrapWithCondition(
        method = "imitateNearbyMobs",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V")
    )
    private static boolean vbp$silentImitation(Level level, Player player, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {
        return sound != null;
    }

    /** Registers the happy ghast as an imitation candidate (native lists it, with an empty sound). */
    @Inject(method = "imitateNearbyMobs", at = @At("HEAD"))
    private static void vbp$happyGhastCandidate(Level level, net.minecraft.world.entity.Entity parrot, CallbackInfoReturnable<Boolean> cir) {
        EntityType<?> ghast = ModEntityTypes.HAPPY_GHAST.get();
        if (ParityConfig.NATIVE_PARROT_IMITATIONS.get()) {
            MOB_SOUND_MAP.putIfAbsent(ghast, BuiltInRegistries.SOUND_EVENT.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity.parrot.ambient")));
        } else {
            MOB_SOUND_MAP.remove(ghast);
        }
    }
}
