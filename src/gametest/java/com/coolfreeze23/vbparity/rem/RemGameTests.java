package com.coolfreeze23.vbparity.rem;

import com.coolfreeze23.vbparity.fdata.text.ObjectTextContents;
import com.coolfreeze23.vbparity.rem.command.NativeResourceOrId;
import com.coolfreeze23.vbparity.rem.particle.DragonBreathPower;
import com.coolfreeze23.vbparity.rem.particle.DragonBreathPowers;
import com.coolfreeze23.vbparity.rem.text.ObjectTextRender;
import com.coolfreeze23.vbparity.rem.worldgen.PackDensityFunctions;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.spawn.SpawnEngineGameTests;
import com.coolfreeze23.vbparity.village.VillageGameTests;
import com.google.gson.JsonElement;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import io.netty.buffer.Unpooled;
import java.io.ByteArrayInputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/**
 * Inline object text fonts, id-or-inline command arguments, suggestion matching, dragon breath power and pack-only
 * density function types, plus a repeat batch for two tests that depend on world state.
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class RemGameTests {
    private static final String T = "mayhem_small";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    // ---------------------------------------------------------------- inline object text

    /** The font and text the first styled piece of an object component visits with. */
    private static String[] firstPiece(MutableComponent component) {
        return component.visit((style, text) -> Optional.of(new String[] {String.valueOf(style.getFont()), text}), Style.EMPTY).orElseThrow();
    }

    @GameTest(template = T)
    public static void rem_object_text_draws_with_object_font(GameTestHelper helper) {
        ResourceLocation font = ResourceLocation.fromNamespaceAndPath("vbparity", "object/rem_test");
        ObjectTextContents contents = new ObjectTextContents(
            new ObjectTextContents.AtlasSprite(ObjectTextContents.DEFAULT_ATLAS, ResourceLocation.withDefaultNamespace("block/stone")), Optional.empty());
        MutableComponent component = MutableComponent.create(contents);
        Function<ObjectTextContents.Info, ResourceLocation> previous = ObjectTextRender.clientFonts();
        ObjectTextRender.setClientFonts(info -> font);
        try {
            String[] on = withSwitch(ParityConfig.NATIVE_OBJECT_TEXT_RENDER, true, () -> firstPiece(component));
            check(font.toString().equals(on[0]) && ObjectTextRender.PLACEHOLDER.equals(on[1]),
                "the object is not drawn with its object font: font " + on[0] + ", text '" + on[1] + "'");
            String[] off = withSwitch(ParityConfig.NATIVE_OBJECT_TEXT_RENDER, false, () -> firstPiece(component));
            check(!ObjectTextRender.PLACEHOLDER.equals(off[1]) && !font.toString().equals(off[0]),
                "switch off: the fallback text should show, got font " + off[0] + ", text '" + off[1] + "'");
        } finally {
            ObjectTextRender.setClientFonts(previous);
        }
        String[] server = withSwitch(ParityConfig.NATIVE_OBJECT_TEXT_RENDER, true, () -> firstPiece(component));
        check(!ObjectTextRender.PLACEHOLDER.equals(server[1]), "without a client font set the fallback text should show, got '" + server[1] + "'");
        helper.succeed();
    }

    // ---------------------------------------------------------------- FIN-SERVER-09 (6): id-or-inline arguments

    @Nullable
    private static CommandSyntaxException parseError(GameTestHelper helper, String command) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        ParseResults<CommandSourceStack> parse = dispatcher.parse(command, server.createCommandSourceStack().withSuppressedOutput());
        return Commands.getParseException(parse);
    }

    private static boolean isNoSuchElement(@Nullable CommandSyntaxException e) {
        return e != null && e.getType() == NativeResourceOrId.ERROR_NO_SUCH_ELEMENT;
    }

    @GameTest(template = T)
    public static void rem_resource_or_id_unknown_id_fails_at_parse(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_RESOURCE_OR_ID_ARGUMENTS, true, () -> {
            CommandSyntaxException table = parseError(helper, "loot spawn 0 0 0 loot minecraft:no_such_table");
            check(isNoSuchElement(table), "an unknown loot table id did not fail at parse with the native error: " + table);
            check(table.getRawMessage() instanceof Component c && c.getContents() instanceof TranslatableContents t
                    && t.getArgs().length == 2 && String.valueOf(t.getArgs()[0]).equals("minecraft:no_such_table")
                    && String.valueOf(t.getArgs()[1]).equals("minecraft:loot_table"),
                "the native error does not name the id and registry: " + table.getRawMessage());
            CommandSyntaxException predicate = parseError(helper, "execute if predicate minecraft:no_such_predicate run say x");
            check(isNoSuchElement(predicate), "an unknown predicate id did not fail at parse with the native error: " + predicate);
            CommandSyntaxException known = parseError(helper, "loot spawn 0 0 0 loot minecraft:chests/simple_dungeon");
            check(known == null, "a known loot table id does not parse: " + known);
            CommandSyntaxException inline = parseError(helper, "loot spawn 0 0 0 loot {pools:[]}");
            check(inline == null, "an inline loot table does not parse: " + inline);
            return null;
        });
        CommandSyntaxException old = withSwitch(ParityConfig.NATIVE_RESOURCE_OR_ID_ARGUMENTS, false,
            () -> parseError(helper, "loot spawn 0 0 0 loot minecraft:no_such_table"));
        check(!isNoSuchElement(old), "switch off: 1.21.1 should not give the native parse-time error");
        helper.succeed();
    }

    // ---------------------------------------------------------------- FIN-SERVER-09 (8): suggestion matching

    private static List<String> suggestions(GameTestHelper helper, String command) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        ParseResults<CommandSourceStack> parse = dispatcher.parse(command, server.createCommandSourceStack().withSuppressedOutput());
        Suggestions suggestions = dispatcher.getCompletionSuggestions(parse).join();
        List<String> texts = new ArrayList<>();
        for (Suggestion s : suggestions.getList()) {
            texts.add(s.getText());
        }
        return texts;
    }

    /**
     * "root" starts no namespace and follows no '_' in any advancement id, so only the native rule (which also splits on
     * '/' and '.') suggests minecraft:story/root for it.
     */
    @GameTest(template = T)
    public static void rem_suggestions_match_after_slash(GameTestHelper helper) {
        String command = "advancement grant @s only root";
        List<String> on = withSwitch(ParityConfig.NATIVE_SUGGESTION_MATCHING, true, () -> suggestions(helper, command));
        check(on.contains("minecraft:story/root"), "'root' does not suggest minecraft:story/root: " + on);
        List<String> off = withSwitch(ParityConfig.NATIVE_SUGGESTION_MATCHING, false, () -> suggestions(helper, command));
        check(!off.contains("minecraft:story/root"), "switch off: 1.21.1 should only match after '_': " + off);
        helper.succeed();
    }

    // ---------------------------------------------------------------- FIN-SERVER-16: dragon_breath{power}

    private static ParticleOptions readParticle(GameTestHelper helper, String text) {
        try {
            return ParticleArgument.readParticle(new StringReader(text), helper.getLevel().registryAccess());
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("'" + text + "' does not parse: " + e.getMessage());
        }
    }

    @GameTest(template = T)
    public static void rem_dragon_breath_power_round_trips(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, level.registryAccess());
        withSwitch(ParityConfig.NATIVE_DRAGON_BREATH_POWER, true, () -> {
            ParticleOptions parsed = readParticle(helper, "dragon_breath{power:3}");
            check(parsed.getType() == ParticleTypes.DRAGON_BREATH, "dragon_breath{power:3} is not a dragon breath particle: " + parsed);
            check(DragonBreathPower.powerOf(parsed) == 3.0F, "the power was not read: " + parsed);
            Tag encoded = ParticleTypes.CODEC.encodeStart(ops, parsed).getOrThrow();
            check(encoded instanceof CompoundTag c && c.getFloat("power") == 3.0F, "the power was not written: " + encoded);
            ParticleOptions decoded = ParticleTypes.CODEC.parse(ops, encoded).getOrThrow();
            check(decoded.equals(parsed), "the power did not round-trip: " + decoded);
            check(readParticle(helper, "dragon_breath") == ParticleTypes.DRAGON_BREATH, "plain dragon_breath is not the plain particle");
            Tag plain = ParticleTypes.CODEC.encodeStart(ops, ParticleTypes.DRAGON_BREATH).getOrThrow();
            check(plain instanceof CompoundTag c && !c.contains("power"), "plain dragon_breath writes a power: " + plain);

            AreaEffectCloud cloud = new AreaEffectCloud(level, 0.0, 0.0, 0.0);
            cloud.setParticle(parsed);
            CompoundTag saved = cloud.saveWithoutId(new CompoundTag());
            AreaEffectCloud loaded = new AreaEffectCloud(level, 0.0, 0.0, 0.0);
            loaded.load(saved);
            check(DragonBreathPower.powerOf(loaded.getParticle()) == 3.0F, "a cloud did not keep its dragon breath power: " + loaded.getParticle());
            check(DragonBreathPowers.cloudPayload(loaded).map(DragonBreathPowers.CloudPower::power).orElse(-1.0F) == 3.0F,
                "a cloud with a power gives clients with the add-on no power payload");
            cloud.discard();
            loaded.discard();

            ClientboundLevelParticlesPacket packet = new ClientboundLevelParticlesPacket(parsed, false, 1.0, 2.0, 3.0, 0.5F, 0.5F, 0.5F, 0.02F, 7);
            Optional<DragonBreathPowers.Particles> payload = DragonBreathPowers.payloadFor(packet);
            check(payload.isPresent() && payload.get().power() == 3.0F && payload.get().count() == 7,
                "clients with the add-on get no power payload: " + payload);
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            ClientboundLevelParticlesPacket.STREAM_CODEC.encode(buf, packet);
            ClientboundLevelParticlesPacket vanilla = ClientboundLevelParticlesPacket.STREAM_CODEC.decode(buf);
            check(vanilla.getParticle() == ParticleTypes.DRAGON_BREATH, "a vanilla client does not get the plain 1.21.1 particle: " + vanilla.getParticle());
            check(DragonBreathPowers.payloadFor(new ClientboundLevelParticlesPacket(ParticleTypes.DRAGON_BREATH, false, 0, 0, 0, 0, 0, 0, 0, 1)).isEmpty(),
                "a plain dragon breath gets a power payload");
            return null;
        });
        ParticleOptions old = withSwitch(ParityConfig.NATIVE_DRAGON_BREATH_POWER, false, () -> readParticle(helper, "dragon_breath{power:3}"));
        check(old == ParticleTypes.DRAGON_BREATH, "switch off: 1.21.1 dragon_breath has no power: " + old);
        helper.succeed();
    }

    // ---------------------------------------------------------------- FIN-WORLDGEN-03: weird_scaled_sampler in packs

    private static final String WEIRD_SAMPLER = "{\"type\":\"minecraft:weird_scaled_sampler\",\"input\":0.0,"
        + "\"noise\":{\"firstOctave\":-11,\"amplitudes\":[1.0]},\"rarity_value_mapper\":\"type_2\"}";

    /** Loads a density function through RegistryDataLoader from a pack that is or is not a known pack; null when it loads. */
    @Nullable
    private static String loadDensityFunction(ServerLevel level, boolean knownPack) {
        Optional<KnownPack> known = knownPack ? Optional.of(KnownPack.vanilla("core")) : Optional.empty();
        PackLocationInfo location = new PackLocationInfo(knownPack ? "vanilla" : "file/rem_test", Component.literal("test"),
            knownPack ? PackSource.BUILT_IN : PackSource.WORLD, known);
        Resource resource = new Resource(new PathPackResources(location, Path.of(".")),
            () -> new ByteArrayInputStream(WEIRD_SAMPLER.getBytes(StandardCharsets.UTF_8)));
        WritableRegistry<DensityFunction> registry = new MappedRegistry<>(Registries.DENSITY_FUNCTION, Lifecycle.stable());
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        ResourceKey<DensityFunction> key = ResourceKey.create(Registries.DENSITY_FUNCTION, ResourceLocation.fromNamespaceAndPath("vbparity", "rem_test"));
        try {
            Method load = RegistryDataLoader.class.getDeclaredMethod("loadElementFromResource", WritableRegistry.class,
                com.mojang.serialization.Decoder.class, RegistryOps.class, ResourceKey.class, Resource.class, RegistrationInfo.class);
            load.setAccessible(true);
            load.invoke(null, registry, DensityFunction.DIRECT_CODEC, ops, key, resource, RegistrationInfo.BUILT_IN);
            check(registry.containsKey(key), "test setup: the density function loaded but was not registered");
            return null;
        } catch (InvocationTargetException e) {
            return String.valueOf(e.getCause().getMessage());
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("test setup: " + e);
        }
    }

    @GameTest(template = T)
    public static void rem_weird_scaled_sampler_rejected_in_datapacks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        withSwitch(ParityConfig.NATIVE_DENSITY_FUNCTION_TYPES, true, () -> {
            String datapack = loadDensityFunction(level, false);
            check(datapack != null && datapack.contains(PackDensityFunctions.TYPE),
                "a datapack weird_scaled_sampler is not rejected with the unknown-type error: " + datapack);
            String vanilla = loadDensityFunction(level, true);
            check(vanilla == null, "a known-pack weird_scaled_sampler is rejected: " + vanilla);
            check(!PackDensityFunctions.readingDatapack(), "the datapack flag leaked out of the load");
            return null;
        });
        String old = withSwitch(ParityConfig.NATIVE_DENSITY_FUNCTION_TYPES, false, () -> loadDensityFunction(level, false));
        check(old == null, "switch off: 1.21.1 loads weird_scaled_sampler from datapacks: " + old);
        helper.succeed();
    }

    // ---------------------------------------------------------------- repeat batch

    private static final int REPEATS = 5;

    /**
     * Runs the two tests that read world state ({@code village_raid_spawn_positions},
     * {@code spawn_zombie_villager_conversion_no_equipment_roll}) five more times, each round in its own batch.
     */
    @GameTestGenerator
    public static Collection<TestFunction> rem_repeat() {
        List<TestFunction> tests = new ArrayList<>();
        for (int round = 1; round <= REPEATS; round++) {
            String batch = "rem_repeat_" + round;
            tests.add(new TestFunction(batch, "rem_repeat_village_raid_spawn_positions_" + round, "vbparity:village_platform",
                Rotation.NONE, 100, 0L, true, false, 1, 1, false, VillageGameTests::village_raid_spawn_positions));
            tests.add(new TestFunction(batch, "rem_repeat_spawn_zombie_villager_conversion_no_equipment_roll_" + round, "vbparity:mayhem_small",
                Rotation.NONE, 100, 0L, true, false, 1, 1, false, SpawnEngineGameTests::spawn_zombie_villager_conversion_no_equipment_roll));
        }
        return tests;
    }
}
