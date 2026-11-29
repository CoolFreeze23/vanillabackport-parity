package com.coolfreeze23.vbparity.vclient;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.jetbrains.annotations.Nullable;

/**
 * CL-15: native block sound types and instruments for vanilla blocks.
 * <ul>
 * <li>{@code SoundType.IRON} (block.iron.*) for the iron block and iron bars, and through native {@code BlockSetType.IRON}
 * for the iron door, iron trapdoor and heavy weighted pressure plate (1.0 volume and pitch; 1.21.1: METAL).
 * The spawner's SoundType.SPAWNER is vblocks/VBlockSounds (VBLK-P04).</li>
 * <li>Copper trumpets: native gives the copper block, cut copper, chiseled copper, cut copper stairs and slabs (waxed or
 * not) {@code TRUMPET}, {@code TRUMPET_EXPOSED}, {@code TRUMPET_WEATHERED} or {@code TRUMPET_OXIDIZED} by oxidation stage
 * (Blocks: COPPER_BLOCK and everything built with ofFullCopy of it).</li>
 * </ul>
 * Nothing here touches {@code Blocks} until a block asks, because the instrument constants are created while
 * {@code Blocks} is still initialising.
 */
public final class NativeBlockSounds {
    private NativeBlockSounds() {
    }

    private static NoteBlockInstrument trumpet;
    private static NoteBlockInstrument trumpetExposed;
    private static NoteBlockInstrument trumpetWeathered;
    private static NoteBlockInstrument trumpetOxidized;
    private static Map<Block, NoteBlockInstrument> instruments;
    private static SoundType iron;

    public static void setTrumpets(NoteBlockInstrument unaffected, NoteBlockInstrument exposed, NoteBlockInstrument weathered, NoteBlockInstrument oxidized) {
        trumpet = unaffected;
        trumpetExposed = exposed;
        trumpetWeathered = weathered;
        trumpetOxidized = oxidized;
    }

    public static NoteBlockInstrument trumpet(int stage) {
        return switch (stage) {
            case 0 -> trumpet;
            case 1 -> trumpetExposed;
            case 2 -> trumpetWeathered;
            default -> trumpetOxidized;
        };
    }

    @Nullable
    public static NoteBlockInstrument instrument(Block block) {
        Map<Block, NoteBlockInstrument> map = instruments;
        if (map == null) {
            map = new IdentityHashMap<>();
            String[] stages = {"", "exposed_", "weathered_", "oxidized_"};
            String[] families = {"copper_block", "cut_copper", "chiseled_copper", "cut_copper_stairs", "cut_copper_slab"};
            for (int stage = 0; stage < 4; stage++) {
                for (String family : families) {
                    String id = stage == 0 ? family : stages[stage] + (family.equals("copper_block") ? "copper" : family);
                    put(map, id, stage);
                    put(map, "waxed_" + id, stage);
                }
            }
            instruments = map;
        }
        return map.get(block);
    }

    private static void put(Map<Block, NoteBlockInstrument> map, String id, int stage) {
        ResourceLocation key = ResourceLocation.withDefaultNamespace(id);
        if (BuiltInRegistries.BLOCK.containsKey(key)) {
            map.put(BuiltInRegistries.BLOCK.get(key), trumpet(stage));
        }
    }

    @Nullable
    public static SoundType soundType(Block block) {
        if (block == Blocks.IRON_BLOCK || block == Blocks.IRON_BARS || block == Blocks.IRON_DOOR || block == Blocks.IRON_TRAPDOOR
            || block == Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE) {
            if (iron == null || !BuiltInRegistries.SOUND_EVENT.containsKey(VClientContent.IRON_BREAK)) {
                iron = make(VClientContent.IRON_BREAK, VClientContent.IRON_STEP, VClientContent.IRON_PLACE, VClientContent.IRON_HIT, VClientContent.IRON_FALL);
            }
            return iron;
        }
        return null;
    }

    private static SoundType make(ResourceLocation breakId, ResourceLocation step, ResourceLocation place, ResourceLocation hit, ResourceLocation fall) {
        return new SoundType(1.0F, 1.0F, VClientContent.sound(breakId), VClientContent.sound(step), VClientContent.sound(place),
            VClientContent.sound(hit), VClientContent.sound(fall));
    }
}
