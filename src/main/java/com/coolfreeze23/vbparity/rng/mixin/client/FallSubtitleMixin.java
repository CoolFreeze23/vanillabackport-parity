package com.coolfreeze23.vbparity.rng.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Fall subtitles (p2-copper / garden residue): 26.2 gives every block's {@code *.fall} sound event the subtitle
 * {@code subtitles.block.generic.fall} ("Block falls"); in 1.21.1 these 99 vanilla events have none. While
 * {@code native_fall_subtitles} is on, an event from this list that is created without a subtitle gets it. Sound lists
 * and every resource pack's entries are left as they are. VB's and the add-on's own fall events already carry it.
 */
@Mixin(targets = "net.minecraft.client.sounds.SoundManager$Preparations")
public abstract class FallSubtitleMixin {
    @Unique
    private static final Set<String> VBP$FALL_EVENTS = Set.of(
        "block.amethyst_block.fall",
        "block.amethyst_cluster.fall",
        "block.ancient_debris.fall",
        "block.anvil.fall",
        "block.azalea.fall",
        "block.azalea_leaves.fall",
        "block.bamboo.fall",
        "block.bamboo_wood.fall",
        "block.bamboo_wood_hanging_sign.fall",
        "block.basalt.fall",
        "block.big_dripleaf.fall",
        "block.bone_block.fall",
        "block.calcite.fall",
        "block.candle.fall",
        "block.cave_vines.fall",
        "block.chain.fall",
        "block.cherry_leaves.fall",
        "block.cherry_sapling.fall",
        "block.cherry_wood.fall",
        "block.cherry_wood_hanging_sign.fall",
        "block.chiseled_bookshelf.fall",
        "block.cobweb.fall",
        "block.copper.fall",
        "block.copper_bulb.fall",
        "block.copper_grate.fall",
        "block.coral_block.fall",
        "block.decorated_pot.fall",
        "block.deepslate.fall",
        "block.deepslate_bricks.fall",
        "block.deepslate_tiles.fall",
        "block.dripstone_block.fall",
        "block.flowering_azalea.fall",
        "block.froglight.fall",
        "block.frogspawn.fall",
        "block.gilded_blackstone.fall",
        "block.glass.fall",
        "block.grass.fall",
        "block.gravel.fall",
        "block.hanging_roots.fall",
        "block.hanging_sign.fall",
        "block.heavy_core.fall",
        "block.honey_block.fall",
        "block.ladder.fall",
        "block.lantern.fall",
        "block.lodestone.fall",
        "block.mangrove_roots.fall",
        "block.metal.fall",
        "block.moss.fall",
        "block.moss_carpet.fall",
        "block.mud.fall",
        "block.mud_bricks.fall",
        "block.muddy_mangrove_roots.fall",
        "block.nether_bricks.fall",
        "block.nether_gold_ore.fall",
        "block.nether_ore.fall",
        "block.nether_sprouts.fall",
        "block.nether_wood.fall",
        "block.nether_wood_hanging_sign.fall",
        "block.netherite_block.fall",
        "block.netherrack.fall",
        "block.nylium.fall",
        "block.packed_mud.fall",
        "block.pink_petals.fall",
        "block.pointed_dripstone.fall",
        "block.polished_deepslate.fall",
        "block.polished_tuff.fall",
        "block.powder_snow.fall",
        "block.rooted_dirt.fall",
        "block.roots.fall",
        "block.sand.fall",
        "block.scaffolding.fall",
        "block.sculk.fall",
        "block.sculk_catalyst.fall",
        "block.sculk_sensor.fall",
        "block.sculk_shrieker.fall",
        "block.sculk_vein.fall",
        "block.shroomlight.fall",
        "block.slime_block.fall",
        "block.small_dripleaf.fall",
        "block.snow.fall",
        "block.soul_sand.fall",
        "block.soul_soil.fall",
        "block.sponge.fall",
        "block.spore_blossom.fall",
        "block.stem.fall",
        "block.stone.fall",
        "block.suspicious_gravel.fall",
        "block.suspicious_sand.fall",
        "block.trial_spawner.fall",
        "block.tuff.fall",
        "block.tuff_bricks.fall",
        "block.vault.fall",
        "block.vine.fall",
        "block.wart_block.fall",
        "block.weeping_vines.fall",
        "block.wet_grass.fall",
        "block.wet_sponge.fall",
        "block.wood.fall",
        "block.wool.fall"
    );

    @ModifyArg(method = "handleRegistration", index = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/WeighedSoundEvents;<init>(Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;)V"))
    private String vbp$nativeFallSubtitle(ResourceLocation location, String subtitle) {
        if (subtitle == null && "minecraft".equals(location.getNamespace()) && VBP$FALL_EVENTS.contains(location.getPath())
            && ParityConfig.on(ParityConfig.NATIVE_FALL_SUBTITLES)) {
            return "subtitles.block.generic.fall";
        }
        return subtitle;
    }
}
