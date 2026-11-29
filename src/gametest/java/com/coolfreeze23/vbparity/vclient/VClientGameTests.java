package com.coolfreeze23.vbparity.vclient;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Server-observable parts of the client slice: CL-01 and CL-15 sound events, block sound types, copper trumpets. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class VClientGameTests {
    private static final String T = "misc_platform";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void withSwitch(ModConfigSpec.BooleanValue value, boolean on, Runnable body) {
        boolean old = value.get();
        value.set(on);
        try {
            body.run();
        } finally {
            value.set(old);
        }
    }

    private static String breakSound(Block block) {
        return block.defaultBlockState().getSoundType().getBreakSound().getLocation().toString();
    }

    private static String instrumentOn(GameTestHelper helper, Block below) {
        BlockPos note = new BlockPos(1, 3, 1);
        helper.setBlock(note.below(), Blocks.STONE);
        helper.setBlock(note, Blocks.NOTE_BLOCK);
        helper.setBlock(note.below(), below);
        BlockState state = helper.getBlockState(note);
        return state.getValue(NoteBlock.INSTRUMENT).getSerializedName();
    }

    /** CL-01: the native ui.hud.bubble_pop event exists (so /playsound accepts it and the breath bar can play it). */
    @GameTest(template = T)
    public static void vclient_bubble_pop_sound_registered(GameTestHelper helper) {
        for (ResourceLocation id : VClientContent.SOUND_IDS) {
            check(BuiltInRegistries.SOUND_EVENT.containsKey(id), "missing sound event " + id);
        }
        helper.succeed();
    }

    /** CL-15: iron block and bars use the native iron set; the spawner uses the native spawner set. */
    @GameTest(template = T)
    public static void vclient_native_block_sound_types(GameTestHelper helper) {
        check(breakSound(Blocks.IRON_BLOCK).equals("minecraft:block.iron.break"), "iron block: " + breakSound(Blocks.IRON_BLOCK));
        check(breakSound(Blocks.IRON_BARS).equals("minecraft:block.iron.break"), "iron bars: " + breakSound(Blocks.IRON_BARS));
        check(breakSound(Blocks.SPAWNER).equals("minecraft:block.spawner.break"), "spawner: " + breakSound(Blocks.SPAWNER));
        check(Blocks.IRON_BLOCK.defaultBlockState().getSoundType().getStepSound().getLocation().getPath().equals("block.iron.step"), "iron step");
        check(Blocks.SPAWNER.defaultBlockState().getSoundType().getFallSound().getLocation().getPath().equals("block.spawner.fall"), "spawner fall");
        for (Block b : new Block[] {Blocks.IRON_DOOR, Blocks.IRON_TRAPDOOR, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE}) {
            check(breakSound(b).equals("minecraft:block.iron.break"), b + " (BlockSetType.IRON): " + breakSound(b));
        }
        check(breakSound(Blocks.CHAIN).equals("minecraft:block.chain.break"), "chain keeps its own set: " + breakSound(Blocks.CHAIN));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void vclient_native_block_sound_types_switch_off(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_BLOCK_SOUNDS, false, () -> {
            check(breakSound(Blocks.IRON_BLOCK).equals("minecraft:block.metal.break"), "iron block (off): " + breakSound(Blocks.IRON_BLOCK));
            check(breakSound(Blocks.SPAWNER).equals("minecraft:block.metal.break"), "spawner (off): " + breakSound(Blocks.SPAWNER));
        });
        helper.succeed();
    }

    /** CL-15: a note block on copper plays the native trumpet of that oxidation stage (waxed or not, cut, chiseled, stairs, slabs). */
    @GameTest(template = T)
    public static void vclient_copper_trumpets(GameTestHelper helper) {
        check(instrumentOn(helper, Blocks.COPPER_BLOCK).equals("trumpet"), "copper block: " + instrumentOn(helper, Blocks.COPPER_BLOCK));
        check(instrumentOn(helper, Blocks.EXPOSED_COPPER).equals("trumpet_exposed"), "exposed: " + instrumentOn(helper, Blocks.EXPOSED_COPPER));
        check(instrumentOn(helper, Blocks.WEATHERED_CUT_COPPER).equals("trumpet_weathered"), "weathered cut: " + instrumentOn(helper, Blocks.WEATHERED_CUT_COPPER));
        check(instrumentOn(helper, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB).equals("trumpet_oxidized"),
            "waxed oxidized cut slab: " + instrumentOn(helper, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB));
        check(instrumentOn(helper, Blocks.WAXED_CHISELED_COPPER).equals("trumpet"), "waxed chiseled: " + instrumentOn(helper, Blocks.WAXED_CHISELED_COPPER));
        check(instrumentOn(helper, Blocks.EXPOSED_CUT_COPPER_STAIRS).equals("trumpet_exposed"), "exposed stairs: " + instrumentOn(helper, Blocks.EXPOSED_CUT_COPPER_STAIRS));
        // Copper that native leaves alone: grate, bulb, door, trapdoor keep the harp.
        check(instrumentOn(helper, Blocks.COPPER_GRATE).equals("harp"), "grate: " + instrumentOn(helper, Blocks.COPPER_GRATE));
        check(instrumentOn(helper, Blocks.COPPER_BULB).equals("harp"), "bulb: " + instrumentOn(helper, Blocks.COPPER_BULB));
        check(instrumentOn(helper, Blocks.IRON_BLOCK).equals("iron_xylophone"), "iron block: " + instrumentOn(helper, Blocks.IRON_BLOCK));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void vclient_copper_trumpets_switch_off(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_BLOCK_SOUNDS, false, () ->
            check(instrumentOn(helper, Blocks.COPPER_BLOCK).equals("harp"), "copper block (off): " + instrumentOn(helper, Blocks.COPPER_BLOCK)));
        helper.succeed();
    }

    /** CL-15: the trumpet states parse from commands and datapacks like native, and keep their sound events. */
    @GameTest(template = T)
    public static void vclient_trumpet_states_parse(GameTestHelper helper) {
        for (String name : new String[] {"trumpet", "trumpet_exposed", "trumpet_weathered", "trumpet_oxidized"}) {
            try {
                var result = BlockStateParser.parseForBlock(helper.getLevel().holderLookup(Registries.BLOCK),
                    "minecraft:note_block[instrument=" + name + "]", false);
                var instrument = result.blockState().getValue(NoteBlock.INSTRUMENT);
                check(instrument.getSerializedName().equals(name), "parsed " + instrument.getSerializedName());
                check(instrument.isTunable(), name + " must be tunable");
                check(instrument.getSoundEvent().value().getLocation().getPath().equals("block.note_block." + name),
                    name + " sound " + instrument.getSoundEvent().value().getLocation());
            } catch (Exception e) {
                throw new GameTestAssertException("can't parse " + name + ": " + e.getMessage());
            }
        }
        helper.succeed();
    }
}
