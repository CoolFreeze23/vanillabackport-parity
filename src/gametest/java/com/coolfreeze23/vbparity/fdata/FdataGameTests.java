package com.coolfreeze23.vbparity.fdata;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.fdata.behavior.NativeCauldrons;
import com.coolfreeze23.vbparity.fdata.worldgen.PreliminarySurfaceLevel;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.StringReader;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.storage.loot.ContainerComponentManipulators;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

/** Data formats: FIN-SERVER-10..18, 22; FIN-WORLDGEN-01..03; FIN-BLOCKS-06. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class FdataGameTests {
    private static final String T = "misc_platform";

    // ------------------------------------------------------------------ helpers

    private static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }

    private static RegistryOps<JsonElement> ops(ServerLevel level) {
        return RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
    }

    private static void clear(GameTestHelper h, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    h.getLevel().setBlock(h.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        }
    }

    /** Temporarily gives a holder one more tag (restored before returning). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> void withTag(Holder.Reference<T> holder, TagKey<T> tag, Runnable body) {
        Set<TagKey<T>> previous = holder.tags().collect(Collectors.toSet());
        List<TagKey<T>> extended = new ArrayList<>(previous);
        extended.add(tag);
        try {
            Method bind = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
            bind.setAccessible(true);
            bind.invoke(holder, extended);
            try {
                body.run();
            } finally {
                bind.invoke(holder, new ArrayList<>(previous));
            }
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    private static ItemInteractionResult use(GameTestHelper h, BlockPos rel, Player player, ItemStack stack) {
        BlockPos pos = h.absolutePos(rel);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return h.getLevel().getBlockState(pos).useItemOn(stack, h.getLevel(), player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static void dispense(GameTestHelper h, BlockPos rel) {
        BlockPos pos = h.absolutePos(rel);
        try {
            Method m = DispenserBlock.class.getDeclaredMethod("dispenseFrom", ServerLevel.class, BlockState.class, BlockPos.class);
            m.setAccessible(true);
            m.invoke(Blocks.DISPENSER, h.getLevel(), h.getLevel().getBlockState(pos), pos);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("dispenseFrom: " + e);
        }
    }

    /** A dispenser at rel facing east holding stack; returns what is left in its slot after one dispense. */
    private static ItemStack dispenseOnce(GameTestHelper h, BlockPos rel, ItemStack stack) {
        BlockPos pos = h.absolutePos(rel);
        h.getLevel().setBlock(pos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST), 3);
        DispenserBlockEntity be = (DispenserBlockEntity) h.getLevel().getBlockEntity(pos);
        be.setItem(0, stack);
        dispense(h, rel);
        ItemStack left = be.getItem(0).copy();
        be.clearContent();
        return left;
    }

    // ------------------------------------------------------------------ FIN-SERVER-10 cauldrons

    /** A lava or powder snow bucket on a cauldron with water above does nothing natively; switch off: 1.21.1 fills it. */
    @GameTest(template = T)
    public static void fdata_cauldron_under_water(GameTestHelper h) {
        clear(h, 1, 1, 1, 1, 3, 1);
        BlockPos cauldron = new BlockPos(1, 1, 1);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        for (Item bucket : List.of(Items.LAVA_BUCKET, Items.POWDER_SNOW_BUCKET)) {
            for (boolean on : new boolean[] {true, false}) {
                h.getLevel().setBlock(h.absolutePos(cauldron), Blocks.CAULDRON.defaultBlockState(), 3);
                h.getLevel().setBlock(h.absolutePos(cauldron.above()), Blocks.WATER.defaultBlockState(), 2 | 16);
                ItemStack stack = new ItemStack(bucket);
                ItemInteractionResult result = withSwitch(ParityConfig.NATIVE_CAULDRON_INTERACTIONS, on, () -> use(h, cauldron, player, stack));
                BlockState after = h.getLevel().getBlockState(h.absolutePos(cauldron));
                if (on) {
                    check(result == ItemInteractionResult.CONSUME, bucket + " under water: " + result);
                    check(after.is(Blocks.CAULDRON), bucket + " filled the cauldron under water: " + after);
                    check(player.getMainHandItem().is(bucket), bucket + " bucket emptied: " + player.getMainHandItem());
                } else {
                    check(!after.is(Blocks.CAULDRON), "1.21.1 did not fill under water (test not sensitive): " + after);
                }
            }
        }
        // open air: still filled
        h.getLevel().setBlock(h.absolutePos(cauldron.above()), Blocks.AIR.defaultBlockState(), 2 | 16);
        h.getLevel().setBlock(h.absolutePos(cauldron), Blocks.CAULDRON.defaultBlockState(), 3);
        use(h, cauldron, player, new ItemStack(Items.LAVA_BUCKET));
        check(h.getLevel().getBlockState(h.absolutePos(cauldron)).is(Blocks.LAVA_CAULDRON), "lava bucket in open air did not fill");
        clear(h, 1, 1, 1, 1, 3, 1);
        h.succeed();
    }

    /** Dye washing follows #cauldron_can_remove_dye: an item added to the tag is washed; switch off: only the 1.21.1 list. */
    @GameTest(template = T)
    public static void fdata_cauldron_dye_tag(GameTestHelper h) {
        clear(h, 3, 1, 1, 3, 2, 1);
        BlockPos cauldron = new BlockPos(3, 1, 1);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        BlockState full = Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3);
        check(Items.LEATHER_HELMET.builtInRegistryHolder().is(NativeCauldrons.CAULDRON_CAN_REMOVE_DYE), "leather helmet not in #cauldron_can_remove_dye");

        h.getLevel().setBlock(h.absolutePos(cauldron), full, 3);
        ItemStack helmet = new ItemStack(Items.LEATHER_HELMET);
        helmet.set(DataComponents.DYED_COLOR, new DyedItemColor(0xFF0000, true));
        use(h, cauldron, player, helmet);
        check(!helmet.has(DataComponents.DYED_COLOR), "leather helmet not washed");

        Holder.Reference<Item> stick = Items.STICK.builtInRegistryHolder();
        for (boolean on : new boolean[] {true, false}) {
            h.getLevel().setBlock(h.absolutePos(cauldron), full, 3);
            ItemStack dyed = new ItemStack(Items.STICK);
            dyed.set(DataComponents.DYED_COLOR, new DyedItemColor(DyeColor.BLUE.getTextureDiffuseColor(), true));
            withTag(stick, NativeCauldrons.CAULDRON_CAN_REMOVE_DYE, () -> withSwitch(ParityConfig.NATIVE_CAULDRON_INTERACTIONS, on, () -> use(h, cauldron, player, dyed)));
            if (on) {
                check(!dyed.has(DataComponents.DYED_COLOR), "stick in #cauldron_can_remove_dye not washed");
                check(h.getLevel().getBlockState(h.absolutePos(cauldron)).getValue(LayeredCauldronBlock.LEVEL) == 2, "cauldron level not lowered");
            } else {
                check(dyed.has(DataComponents.DYED_COLOR), "1.21.1 washed a tagged stick (test not sensitive)");
            }
        }
        clear(h, 3, 1, 1, 3, 2, 1);
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-SERVER-11, 12 dispensers

    /** A dispensed flint and steel facing stone loses durability natively; switch off: 1.21.1 fails and keeps it. */
    @GameTest(template = T)
    public static void fdata_flint_dispense_nothing_to_light(GameTestHelper h) {
        clear(h, 1, 1, 3, 2, 1, 3);
        h.getLevel().setBlock(h.absolutePos(new BlockPos(2, 1, 3)), Blocks.STONE.defaultBlockState(), 3);
        ItemStack on = withSwitch(ParityConfig.NATIVE_FLINT_DISPENSE, true, () -> dispenseOnce(h, new BlockPos(1, 1, 3), new ItemStack(Items.FLINT_AND_STEEL)));
        ItemStack off = withSwitch(ParityConfig.NATIVE_FLINT_DISPENSE, false, () -> dispenseOnce(h, new BlockPos(1, 1, 3), new ItemStack(Items.FLINT_AND_STEEL)));
        check(on.is(Items.FLINT_AND_STEEL) && on.getDamageValue() == 1, "native: flint and steel should lose 1 durability, got " + on + " damage " + on.getDamageValue());
        check(off.is(Items.FLINT_AND_STEEL) && off.getDamageValue() == 0, "1.21.1 damaged the flint and steel (test not sensitive): " + off.getDamageValue());
        clear(h, 1, 1, 3, 2, 1, 3);
        h.succeed();
    }

    private static ItemStack nothingEgg(Item egg) {
        ItemStack stack = new ItemStack(egg);
        CompoundTag data = new CompoundTag();
        data.putString("id", "minecraft:player");
        stack.set(DataComponents.ENTITY_DATA, CustomData.of(data));
        return stack;
    }

    /**
     * A dispensed spawn egg that spawns nothing is kept natively (vanilla egg and a VanillaBackport egg); switch off:
     * 1.21.1 and NeoForge use it up.
     */
    @GameTest(template = T)
    public static void fdata_spawn_egg_dispense_nothing(GameTestHelper h) {
        clear(h, 1, 1, 5, 2, 2, 5);
        Item vbEgg = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace("camel_husk_spawn_egg"));
        check(vbEgg != Items.AIR, "camel_husk_spawn_egg missing");
        for (Item egg : List.of(Items.ZOMBIE_SPAWN_EGG, vbEgg)) {
            ItemStack on = withSwitch(ParityConfig.NATIVE_SPAWN_EGG_DISPENSE, true, () -> dispenseOnce(h, new BlockPos(1, 1, 5), nothingEgg(egg)));
            ItemStack off = withSwitch(ParityConfig.NATIVE_SPAWN_EGG_DISPENSE, false, () -> dispenseOnce(h, new BlockPos(1, 1, 5), nothingEgg(egg)));
            check(on.is(egg) && on.getCount() == 1, egg + ": native keeps the egg, got " + on);
            check(off.isEmpty(), egg + ": 1.21.1 kept the egg (test not sensitive): " + off);
        }
        // a real spawn still uses the egg
        ItemStack used = dispenseOnce(h, new BlockPos(1, 1, 5), new ItemStack(Items.PIG_SPAWN_EGG));
        check(used.isEmpty(), "pig egg not used: " + used);
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Pig.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(0, 0, 4))).inflate(3))
            .forEach(net.minecraft.world.entity.Entity::discard);
        clear(h, 1, 1, 5, 2, 2, 5);
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-SERVER-13..15 text components

    private static Component parse(ServerLevel level, String json) {
        return ComponentSerialization.CODEC.parse(ops(level), JsonParser.parseString(json)).getOrThrow();
    }

    private static MutableComponent resolve(ServerLevel level, Component component) {
        CommandSourceStack source = level.getServer().createCommandSourceStack().withLevel(level);
        try {
            return ComponentUtils.updateForEntity(source, component, null, 0);
        } catch (Exception e) {
            throw new GameTestAssertException("resolve: " + e);
        }
    }

    private static boolean anyColor(Component c, ChatFormatting color) {
        if (TextColor.fromLegacyFormat(color).equals(c.getStyle().getColor())) {
            return true;
        }
        for (Component sibling : c.getSiblings()) {
            if (anyColor(sibling, color)) {
                return true;
            }
        }
        return false;
    }

    private static boolean anyStyled(Component c) {
        if (!c.getStyle().isEmpty()) {
            return true;
        }
        for (Component sibling : c.getSiblings()) {
            if (anyStyled(sibling)) {
                return true;
            }
        }
        return false;
    }

    /** nbt components: highlighted SNBT, the plain flag, interpret decoding the NBT itself; switch off: 1.21.1 strings. */
    @GameTest(template = T)
    public static void fdata_nbt_text(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("vbparity", "fdata_text");
        CompoundTag data = new CompoundTag();
        data.putString("Name", "Steve");
        data.put("N", ByteTag.valueOf((byte) 1));
        CompoundTag text = new CompoundTag();
        text.putString("text", "hi");
        text.putByte("bold", (byte) 1);
        data.put("Txt", text);
        level.getServer().getCommandStorage().set(id, data);
        String src = ",\"storage\":\"vbparity:fdata_text\"}";

        Component name = parse(level, "{\"nbt\":\"Name\"" + src);
        Component number = parse(level, "{\"nbt\":\"N\"" + src);
        Component plain = parse(level, "{\"nbt\":\"N\",\"plain\":true" + src);
        Component interpret = parse(level, "{\"nbt\":\"Txt\",\"interpret\":true" + src);

        MutableComponent nameOn = withSwitch(ParityConfig.NATIVE_NBT_TEXT, true, () -> resolve(level, name));
        check(nameOn.getString().equals("\"Steve\""), "native string: " + nameOn.getString());
        check(anyColor(nameOn, ChatFormatting.GREEN), "native string not green: " + nameOn);
        MutableComponent numberOn = withSwitch(ParityConfig.NATIVE_NBT_TEXT, true, () -> resolve(level, number));
        check(numberOn.getString().equals("1b") && anyColor(numberOn, ChatFormatting.GOLD) && anyColor(numberOn, ChatFormatting.RED),
            "native byte: " + numberOn);
        MutableComponent plainOn = withSwitch(ParityConfig.NATIVE_NBT_TEXT, true, () -> resolve(level, plain));
        check(plainOn.getString().equals("1b") && !anyStyled(plainOn), "plain byte: " + plainOn);
        MutableComponent interpretOn = withSwitch(ParityConfig.NATIVE_NBT_TEXT, true, () -> resolve(level, interpret));
        check(interpretOn.getString().equals("hi") && interpretOn.getStyle().isBold(), "interpret: " + interpretOn + " / " + interpretOn.getString());

        MutableComponent nameOff = withSwitch(ParityConfig.NATIVE_NBT_TEXT, false, () -> resolve(level, name));
        check(nameOff.getString().equals("Steve"), "1.21.1 string (test not sensitive): " + nameOff.getString());
        MutableComponent interpretOff = withSwitch(ParityConfig.NATIVE_NBT_TEXT, false, () -> resolve(level, interpret));
        check(!(interpretOff.getString().equals("hi") && interpretOff.getStyle().isBold()), "1.21.1 decoded typed NBT (test not sensitive)");

        DataResult<Component> both = ComponentSerialization.CODEC.parse(ops(level),
            JsonParser.parseString("{\"nbt\":\"N\",\"plain\":true,\"interpret\":true" + src));
        check(both.error().isPresent(), "interpret + plain loaded");
        // plain survives a save
        JsonElement saved = ComponentSerialization.CODEC.encodeStart(ops(level), plain).getOrThrow();
        check(saved.toString().contains("\"plain\":true"), "plain lost on save: " + saved);
        level.getServer().getCommandStorage().set(id, new CompoundTag());
        h.succeed();
    }

    /** Object components load (atlas and player), show their fallback text and save in the native form. */
    @GameTest(template = T)
    public static void fdata_object_text(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Component atlas = parse(level, "{\"object\":\"atlas\",\"sprite\":\"block/stone\"}");
        check(atlas.getString().equals("[block/stone]"), "atlas default fallback: " + atlas.getString());
        Component other = parse(level, "{\"object\":\"atlas\",\"atlas\":\"minecraft:items\",\"sprite\":\"item/apple\"}");
        check(other.getString().equals("[item/apple@items]"), "atlas fallback with atlas: " + other.getString());
        Component head = parse(level, "{\"object\":\"player\",\"player\":\"Steve\"}");
        check(head.getString().equals("[Steve head]"), "player fallback: " + head.getString());
        Component fallback = parse(level, "{\"text\":\"a \",\"extra\":[{\"sprite\":\"block/stone\",\"fallback\":\"rock\"}]}");
        check(fallback.getString().equals("a rock"), "explicit fallback: " + fallback.getString());
        Component resolved = resolve(level, head);
        check(resolved.getString().equals("[Steve head]"), "resolved: " + resolved.getString());
        JsonElement saved = ComponentSerialization.CODEC.encodeStart(ops(level), atlas).getOrThrow();
        check(saved.isJsonObject() && "atlas".equals(saved.getAsJsonObject().get("object").getAsString()), "saved: " + saved);
        Component again = ComponentSerialization.CODEC.parse(ops(level), saved).getOrThrow();
        check(again.getString().equals("[block/stone]"), "round trip: " + again.getString());
        h.succeed();
    }

    /** Invalid selectors, NBT paths, coordinates and entity sources fail to load natively; switch off: they load (empty). */
    @GameTest(template = T)
    public static void fdata_text_validation(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        List<String> bad = List.of(
            "{\"selector\":\"@q\"}",
            "{\"nbt\":\"a[x]\",\"storage\":\"vbparity:x\"}",
            "{\"nbt\":\"a\",\"block\":\"~ ~\"}",
            "{\"nbt\":\"a\",\"entity\":\"@q\"}");
        for (String json : bad) {
            DataResult<Component> on = withSwitch(ParityConfig.NATIVE_TEXT_COMPONENT_VALIDATION, true,
                () -> ComponentSerialization.CODEC.parse(ops(level), JsonParser.parseString(json)));
            DataResult<Component> off = withSwitch(ParityConfig.NATIVE_TEXT_COMPONENT_VALIDATION, false,
                () -> ComponentSerialization.CODEC.parse(ops(level), JsonParser.parseString(json)));
            check(on.error().isPresent(), "native loaded " + json);
            check(off.result().isPresent(), "1.21.1 rejected " + json + " (test not sensitive)");
        }
        check(ComponentSerialization.CODEC.parse(ops(level), JsonParser.parseString("{\"selector\":\"@p\"}")).result().isPresent(), "valid selector rejected");
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-SERVER-16 particles

    private static ParticleOptions particle(ServerLevel level, String text) {
        try {
            return ParticleArgument.readParticle(new StringReader(text), level.registryAccess());
        } catch (Exception e) {
            throw new GameTestAssertException("particle " + text + ": " + e.getMessage());
        }
    }

    /** dust and dust_color_transition read RGB integer colours as natively; the vector form still works. */
    @GameTest(template = T)
    public static void fdata_dust_int_colors(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        DustParticleOptions dust = (DustParticleOptions) particle(level, "dust{color:16711680,scale:1.0f}");
        check(dust.getColor().equals(new Vector3f(1.0F, 0.0F, 0.0F), 1.0E-6F) && dust.getScale() == 1.0F, "int dust: " + dust.getColor());
        DustParticleOptions vector = (DustParticleOptions) particle(level, "dust{color:[0.0f,1.0f,0.0f],scale:2.0f}");
        check(vector.getColor().equals(new Vector3f(0.0F, 1.0F, 0.0F), 1.0E-6F), "vector dust: " + vector.getColor());
        DustColorTransitionOptions transition = (DustColorTransitionOptions) particle(level, "dust_color_transition{from_color:255,to_color:[1.0f,1.0f,1.0f],scale:1.0f}");
        check(transition.getFromColor().equals(new Vector3f(0.0F, 0.0F, 1.0F), 1.0E-6F) && transition.getToColor().equals(new Vector3f(1.0F, 1.0F, 1.0F), 1.0E-6F),
            "transition: " + transition.getFromColor() + " -> " + transition.getToColor());
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-SERVER-17 stats

    /** Time stats in minutes read "min"; switch off: 1.21.1 "m". */
    @GameTest(template = T)
    public static void fdata_stat_minutes(GameTestHelper h) {
        var stat = Stats.CUSTOM.get(Stats.PLAY_TIME, StatFormatter.TIME);
        String on = withSwitch(ParityConfig.NATIVE_STAT_TIME_SUFFIX, true, () -> stat.format(20 * 60 * 10));
        String off = withSwitch(ParityConfig.NATIVE_STAT_TIME_SUFFIX, false, () -> stat.format(20 * 60 * 10));
        check(on.equals("10.00 min"), "native: " + on);
        check(off.equals("10.00 m"), "1.21.1 (test not sensitive): " + off);
        check(stat.format(20 * 10).equals("10.0 s"), "seconds changed: " + stat.format(200));
        check(Stats.CUSTOM.get(Stats.WALK_ONE_CM, StatFormatter.DISTANCE).format(100 * 100).endsWith(" m"), "distance changed");
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-SERVER-18 tags

    /** The native grouping tags exist for blocks and items. */
    @GameTest(template = T)
    public static void fdata_grouping_tags(GameTestHelper h) {
        List<Pair<String, Block>> members = List.of(Pair.of("concrete", Blocks.WHITE_CONCRETE), Pair.of("concrete_powders", Blocks.BLACK_CONCRETE_POWDER),
            Pair.of("glazed_terracotta", Blocks.RED_GLAZED_TERRACOTTA), Pair.of("mud", Blocks.MUDDY_MANGROVE_ROOTS), Pair.of("moss_blocks", Blocks.MOSS_BLOCK),
            Pair.of("grass_blocks", Blocks.MYCELIUM));
        for (Pair<String, Block> m : members) {
            ResourceLocation id = ResourceLocation.withDefaultNamespace(m.getFirst());
            check(m.getSecond().defaultBlockState().is(TagKey.create(Registries.BLOCK, id)), "block tag " + id + " misses " + m.getSecond());
            check(m.getSecond().asItem().builtInRegistryHolder().is(TagKey.create(Registries.ITEM, id)), "item tag " + id + " misses " + m.getSecond());
        }
        Block paleMoss = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace("pale_moss_block"));
        check(paleMoss.defaultBlockState().is(TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("moss_blocks"))), "pale moss not in #moss_blocks");
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-SERVER-22 pack metadata

    /** Pack.Metadata.toString hashes an empty FeatureFlagSet whose extended mask is null in NeoForge 21.1; describe it by hand. */
    private static String desc(Pack.Metadata m) {
        return m == null ? "null" : m.description().getString() + " " + m.compatibility() + " " + m.overlays();
    }

    private static Pack.Metadata readPack(Path dir, String mcmeta) {
        try {
            Files.writeString(dir.resolve("pack.mcmeta"), mcmeta, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new GameTestAssertException("write: " + e);
        }
        int version = SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA);
        try {
            return Pack.readPackMetadata(new PackLocationInfo("vbparity_fdata_test", Component.literal("t"), PackSource.DEFAULT, Optional.empty()),
                new PathPackResources.PathResourcesSupplier(dir), version);
        } catch (RuntimeException e) {
            StringBuilder trace = new StringBuilder(String.valueOf(e));
            StackTraceElement[] frames = e.getStackTrace();
            for (int i = 0; i < Math.min(8, frames.length); i++) {
                trace.append(" @ ").append(frames[i]);
            }
            throw new GameTestAssertException("reading " + mcmeta + ": " + trace);
        }
    }

    /** pack.mcmeta in the current game's format loads with native compatibility and overlays; switch off: 1.21.1 drops it. */
    @GameTest(template = T)
    public static void fdata_pack_metadata(GameTestHelper h) {
        Path dir;
        try {
            dir = Files.createTempDirectory("vbp-fdata-pack");
        } catch (Exception e) {
            throw new GameTestAssertException("temp dir: " + e);
        }
        String modern = "{\"pack\":{\"description\":\"d\",\"min_format\":[107,1],\"max_format\":107}}";
        String descriptionOnly = "{\"pack\":{\"description\":\"d\"}}";
        String old = "{\"pack\":{\"description\":\"d\",\"min_format\":90,\"max_format\":95}}";
        String legacy = "{\"pack\":{\"description\":\"d\",\"pack_format\":48}}";
        String overlays = "{\"pack\":{\"description\":\"d\",\"pack_format\":48},\"overlays\":{\"entries\":["
            + "{\"min_format\":100,\"max_format\":[110,2],\"directory\":\"ov_new\"},{\"formats\":[48,48],\"directory\":\"ov_old\"},"
            + "{\"min_format\":50,\"max_format\":60,\"directory\":\"ov_mid\"},{\"formats\":[1,10],\"directory\":\"ov_ancient\"}]}}";

        Pack.Metadata m = withSwitch(ParityConfig.NATIVE_PACK_METADATA, true, () -> readPack(dir, modern));
        check(m != null && m.compatibility() == PackCompatibility.COMPATIBLE, "min/max_format pack: " + desc(m));
        check(withSwitch(ParityConfig.NATIVE_PACK_METADATA, false, () -> readPack(dir, modern)) == null, "1.21.1 loaded a min_format-only pack (test not sensitive)");

        m = withSwitch(ParityConfig.NATIVE_PACK_METADATA, true, () -> readPack(dir, descriptionOnly));
        check(m != null && !m.compatibility().isCompatible() && m.description().getString().equals("d"), "description-only pack: " + desc(m));
        check(withSwitch(ParityConfig.NATIVE_PACK_METADATA, false, () -> readPack(dir, descriptionOnly)) == null, "1.21.1 loaded a description-only pack");

        m = withSwitch(ParityConfig.NATIVE_PACK_METADATA, true, () -> readPack(dir, old));
        check(m != null && m.compatibility() == PackCompatibility.TOO_OLD, "90..95 pack: " + desc(m));

        Pack.Metadata legacyOn = withSwitch(ParityConfig.NATIVE_PACK_METADATA, true, () -> readPack(dir, legacy));
        check(legacyOn != null && legacyOn.compatibility() == PackCompatibility.COMPATIBLE && legacyOn.overlays().isEmpty(), "1.21.1 pack changed: " + desc(legacyOn));

        m = withSwitch(ParityConfig.NATIVE_PACK_METADATA, true, () -> readPack(dir, overlays));
        check(m != null && m.overlays().equals(List.of("ov_new", "ov_old")), "overlays: " + (m == null ? null : m.overlays()));
        Pack.Metadata overlaysOff = withSwitch(ParityConfig.NATIVE_PACK_METADATA, false, () -> readPack(dir, overlays));
        check(overlaysOff == null || !overlaysOff.overlays().contains("ov_new"), "1.21.1 read min_format overlays (test not sensitive): " + desc(overlaysOff));
        try {
            Files.deleteIfExists(dir.resolve("pack.mcmeta"));
            Files.deleteIfExists(dir);
        } catch (Exception ignored) {
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-WORLDGEN-01..03

    /** /locate biome on a single-biome source clamps Y to the build range; switch off: the caller's Y. */
    @GameTest(template = T)
    public static void fdata_fixed_biome_locate_y(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Holder<Biome> plains = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        FixedBiomeSource source = new FixedBiomeSource(plains);
        BlockPos high = new BlockPos(5, level.getMaxBuildHeight() + 50, 5);
        BlockPos low = new BlockPos(5, level.getMinBuildHeight() - 10, 5);
        BlockPos inside = new BlockPos(5, 70, 5);
        var sampler = level.getChunkSource().randomState().sampler();
        Pair<BlockPos, Holder<Biome>> highOn = withSwitch(ParityConfig.NATIVE_FIXED_BIOME_LOCATE_Y, true,
            () -> source.findClosestBiome3d(high, 64, 32, 64, b -> true, sampler, level));
        Pair<BlockPos, Holder<Biome>> lowOn = withSwitch(ParityConfig.NATIVE_FIXED_BIOME_LOCATE_Y, true,
            () -> source.findClosestBiome3d(low, 64, 32, 64, b -> true, sampler, level));
        Pair<BlockPos, Holder<Biome>> insideOn = source.findClosestBiome3d(inside, 64, 32, 64, b -> true, sampler, level);
        Pair<BlockPos, Holder<Biome>> highOff = withSwitch(ParityConfig.NATIVE_FIXED_BIOME_LOCATE_Y, false,
            () -> source.findClosestBiome3d(high, 64, 32, 64, b -> true, sampler, level));
        check(highOn.getFirst().getY() == level.getMaxBuildHeight(), "high: " + highOn.getFirst());
        check(lowOn.getFirst().getY() == level.getMinBuildHeight() + 1, "low: " + lowOn.getFirst());
        check(insideOn.getFirst().equals(inside), "inside: " + insideOn.getFirst());
        check(highOff.getFirst().equals(high), "1.21.1 clamped (test not sensitive): " + highOff.getFirst());
        h.succeed();
    }

    /** Charged-projectile loot contents drop empty stacks; switch off: 1.21.1 keeps the air stack (crossbow looks loaded). */
    @GameTest(template = T)
    public static void fdata_charged_projectile_contents(GameTestHelper h) {
        ChargedProjectiles on = withSwitch(ParityConfig.NATIVE_CHARGED_PROJECTILE_CONTENTS, true,
            () -> ContainerComponentManipulators.CHARGED_PROJECTILES.setContents(ChargedProjectiles.EMPTY, Stream.of(ItemStack.EMPTY, new ItemStack(Items.ARROW))));
        ChargedProjectiles empty = withSwitch(ParityConfig.NATIVE_CHARGED_PROJECTILE_CONTENTS, true,
            () -> ContainerComponentManipulators.CHARGED_PROJECTILES.setContents(ChargedProjectiles.EMPTY, Stream.of(ItemStack.EMPTY)));
        ChargedProjectiles off = withSwitch(ParityConfig.NATIVE_CHARGED_PROJECTILE_CONTENTS, false,
            () -> ContainerComponentManipulators.CHARGED_PROJECTILES.setContents(ChargedProjectiles.EMPTY, Stream.of(ItemStack.EMPTY, new ItemStack(Items.ARROW))));
        check(on.getItems().size() == 1 && on.getItems().get(0).is(Items.ARROW), "native contents: " + on.getItems());
        check(empty.isEmpty(), "set_count 0 crossbow still charged: " + empty.getItems());
        check(off.getItems().size() == 2, "1.21.1 dropped the empty stack (test not sensitive): " + off.getItems());
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.set(DataComponents.CHARGED_PROJECTILES, empty);
        check(ItemStack.CODEC.encodeStart(ops(h.getLevel()), crossbow).result().isPresent(), "crossbow with native contents does not save");
        h.succeed();
    }

    private static double density(ServerLevel level, String json, int y) {
        DensityFunction f = DensityFunction.DIRECT_CODEC.parse(ops(level), JsonParser.parseString(json)).getOrThrow();
        return f.compute(new DensityFunction.SinglePointContext(0, y, 0));
    }

    /** interval_select, find_top_surface and invert load and compute like the current game. */
    @GameTest(template = T)
    public static void fdata_density_function_types(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        check(density(level, "{\"type\":\"minecraft:interval_select\",\"input\":0.5,\"thresholds\":[0.0,1.0],\"functions\":[1.0,2.0,3.0]}", 0) == 2.0,
            "interval_select middle");
        check(density(level, "{\"type\":\"minecraft:interval_select\",\"input\":5.0,\"thresholds\":[0.0,1.0],\"functions\":[1.0,2.0,3.0]}", 0) == 3.0,
            "interval_select last");
        check(DensityFunction.DIRECT_CODEC.parse(ops(level), JsonParser.parseString(
            "{\"type\":\"minecraft:interval_select\",\"input\":0.5,\"thresholds\":[1.0,0.0],\"functions\":[1.0,2.0,3.0]}")).error().isPresent(),
            "unordered thresholds loaded");
        String gradient = "{\"type\":\"minecraft:y_clamped_gradient\",\"from_y\":0,\"to_y\":100,\"from_value\":1.0,\"to_value\":-1.0}";
        check(density(level, "{\"type\":\"minecraft:find_top_surface\",\"density\":" + gradient + ",\"upper_bound\":200.0,\"lower_bound\":-64,\"cell_height\":8}", 0)
            == 48.0, "find_top_surface");
        check(density(level, "{\"type\":\"minecraft:invert\",\"argument\":4.0}", 0) == 0.25, "invert");
        h.succeed();
    }

    /** The current game's overworld noise settings (preliminary_surface_level router) load, and NoiseChunk uses that height. */
    @GameTest(template = T)
    public static void fdata_native_noise_router(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        JsonElement json;
        try (InputStream in = FdataGameTests.class.getResourceAsStream("/vbparity_test/fdata/native_overworld_noise_settings.json")) {
            json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new GameTestAssertException("read: " + e);
        }
        DataResult<NoiseGeneratorSettings> decoded = NoiseGeneratorSettings.DIRECT_CODEC.parse(ops(level), json);
        check(decoded.result().isPresent(), "native overworld noise settings: " + decoded.error().map(e -> e.message()).map(m -> m.length() > 600 ? m.substring(0, 600) : m).orElse(""));
        NoiseGeneratorSettings settings = decoded.getOrThrow();
        check(settings.noiseRouter().initialDensityWithoutJaggedness() instanceof PreliminarySurfaceLevel, "router field not bridged");
        JsonElement saved = NoiseGeneratorSettings.DIRECT_CODEC.encodeStart(ops(level), settings).getOrThrow();
        JsonObject router = saved.getAsJsonObject().getAsJsonObject("noise_router");
        check(router.has("preliminary_surface_level") && !router.has("initial_density_without_jaggedness"), "router saved as " + router.keySet());

        RandomState random = RandomState.create(settings, level.registryAccess().lookupOrThrow(Registries.NOISE), 1234L);
        ChunkPos chunkPos = new ChunkPos(h.absolutePos(BlockPos.ZERO));
        ProtoChunk chunk = new ProtoChunk(chunkPos, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
        NoiseChunk noise = NoiseChunk.forChunk(chunk, random, Beardifier.forStructuresInChunk(level.structureManager(), chunkPos), settings,
            (x, y, z) -> new Aquifer.FluidStatus(-54, Blocks.WATER.defaultBlockState()), Blender.empty());
        PreliminarySurfaceLevel psl = (PreliminarySurfaceLevel) random.router().initialDensityWithoutJaggedness();
        int x = chunkPos.getMinBlockX();
        int z = chunkPos.getMinBlockZ();
        int expected = psl.surfaceAt(QuartPos.toBlock(QuartPos.fromBlock(x)), QuartPos.toBlock(QuartPos.fromBlock(z)));
        int actual = noise.preliminarySurfaceLevel(x, z);
        check(actual == expected, "NoiseChunk preliminary surface " + actual + " != native " + expected);
        check(actual >= -64 && actual <= 400, "implausible surface " + actual);
        h.succeed();
    }

    /** A superflat layer needs an existing block; switch off: 1.21.1 reads a missing or unknown block as air. */
    @GameTest(template = T)
    public static void fdata_flat_layer_block(GameTestHelper h) {
        for (String json : List.of("{\"height\":1}", "{\"height\":1,\"block\":\"minecraft:not_a_block\"}")) {
            DataResult<FlatLayerInfo> on = withSwitch(ParityConfig.NATIVE_FLAT_LAYER_BLOCK, true, () -> FlatLayerInfo.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)));
            DataResult<FlatLayerInfo> off = withSwitch(ParityConfig.NATIVE_FLAT_LAYER_BLOCK, false, () -> FlatLayerInfo.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)));
            check(on.error().isPresent(), "native loaded " + json);
            check(off.result().map(l -> l.getBlockState().isAir()).orElse(false), "1.21.1 did not read " + json + " as air (test not sensitive)");
        }
        DataResult<FlatLayerInfo> stone = FlatLayerInfo.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"height\":2,\"block\":\"minecraft:stone\"}"));
        check(stone.result().map(l -> l.getBlockState().is(Blocks.STONE) && l.getHeight() == 2).orElse(false), "stone layer");
        h.succeed();
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-06

    private static boolean mayPlaceOn(Block plant, BlockState ground, GameTestHelper h) {
        try {
            Method m = net.minecraft.world.level.block.BushBlock.class.getDeclaredMethod("mayPlaceOn", BlockState.class, net.minecraft.world.level.BlockGetter.class,
                BlockPos.class);
            m.setAccessible(true);
            return (boolean) m.invoke(plant, ground, h.getLevel(), h.absolutePos(BlockPos.ZERO));
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("mayPlaceOn: " + e);
        }
    }

    /** Tall seagrass reads #cannot_support_seagrass and pitcher crops #supports_crops (a block added to the tag counts). */
    @GameTest(template = T)
    public static void fdata_support_tags(GameTestHelper h) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        check(mayPlaceOn(Blocks.TALL_SEAGRASS, stone, h), "tall seagrass on stone");
        check(!mayPlaceOn(Blocks.TALL_SEAGRASS, Blocks.MAGMA_BLOCK.defaultBlockState(), h), "tall seagrass on magma");
        withTag(Blocks.STONE.builtInRegistryHolder(), NativeBlockTags.CANNOT_SUPPORT_SEAGRASS,
            () -> check(!mayPlaceOn(Blocks.TALL_SEAGRASS, stone, h), "tall seagrass ignores #cannot_support_seagrass"));
        check(!mayPlaceOn(Blocks.PITCHER_CROP, stone, h), "pitcher crop on stone");
        check(mayPlaceOn(Blocks.PITCHER_CROP, Blocks.FARMLAND.defaultBlockState(), h), "pitcher crop on farmland");
        withTag(Blocks.STONE.builtInRegistryHolder(), NativeBlockTags.SUPPORTS_CROPS,
            () -> check(mayPlaceOn(Blocks.PITCHER_CROP, stone, h), "pitcher crop ignores #supports_crops"));
        h.succeed();
    }
}
