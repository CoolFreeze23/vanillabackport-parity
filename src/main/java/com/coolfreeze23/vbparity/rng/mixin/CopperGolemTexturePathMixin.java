package com.coolfreeze23.vbparity.rng.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.golem.copper_golem.CopperGolemOxidationLevels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * p2-copper residue: the copper golem textures at the current game's paths
 * ({@code copper_golem_exposed.png}, {@code copper_golem_eyes_exposed.png}, ...) instead of VB's
 * ({@code exposed_copper_golem.png}, {@code exposed_copper_golem_eyes.png}, ...), so resource packs made for the
 * current game apply. The pixels are the same; the native files are shipped at the native paths.
 */
@Mixin(value = CopperGolemOxidationLevels.class, remap = false)
public abstract class CopperGolemTexturePathMixin {
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/resources/ResourceLocation;withDefaultNamespace(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"))
    private static String vbp$nativeTexturePath(String path) {
        String prefix = "textures/entity/copper_golem/";
        for (String stage : new String[] {"exposed", "weathered", "oxidized"}) {
            if (path.equals(prefix + stage + "_copper_golem.png")) {
                return prefix + "copper_golem_" + stage + ".png";
            }
            if (path.equals(prefix + stage + "_copper_golem_eyes.png")) {
                return prefix + "copper_golem_eyes_" + stage + ".png";
            }
        }
        return path;
    }
}
