package com.coolfreeze23.vbparity.fcmd;

import static com.coolfreeze23.vbparity.fcmd.FcmdRunner.check;
import static com.coolfreeze23.vbparity.fcmd.FcmdRunner.with;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanList;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Command and server fixes: FIN-SERVER-01..09, 24, 26. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public final class FcmdGameTests {
    private static final String T = "mayhem_small";

    private FcmdGameTests() {
    }

    private static List<? extends Entity> select(FcmdRunner r, String selector) {
        try {
            EntitySelector parsed = new EntitySelectorParser(new StringReader(selector), true).parse();
            return parsed.findEntities(r.source());
        } catch (CommandSyntaxException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("'" + selector + "' failed: " + e.getMessage());
        }
    }

    /** The error key when the selector does not parse, "" when it does. */
    private static String selectorError(String selector) {
        try {
            new EntitySelectorParser(new StringReader(selector), true).parse();
            return "";
        } catch (CommandSyntaxException e) {
            return FcmdRunner.key(e);
        }
    }

    private static void killTagged(FcmdRunner r, String tag) {
        r.quiet("kill @e[type=!player,tag=" + tag + "]");
    }

    private static BlockPos chest(GameTestHelper helper, ItemStack content) {
        BlockPos rel = new BlockPos(1, 2, 1);
        helper.setBlock(rel, Blocks.AIR);
        helper.setBlock(rel, Blocks.CHEST);
        ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(rel);
        chest.setItem(0, content);
        return helper.absolutePos(rel);
    }

    private static String xyz(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    // ---- FIN-SERVER-01 ----

    @GameTest(template = T)
    public static void fcmd_selector_team_any_entity(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        killTagged(r, "fcmd_team");
        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        PlayerTeam old = scoreboard.getPlayerTeam("fcmd_red");
        if (old != null) {
            scoreboard.removePlayerTeam(old);
        }
        PlayerTeam team = scoreboard.addPlayerTeam("fcmd_red");
        Marker marker = helper.spawn(EntityType.MARKER, new BlockPos(1, 2, 1));
        marker.addTag("fcmd_team");
        try {
            scoreboard.addPlayerToTeam(marker.getScoreboardName(), team);
            check(select(r, "@e[type=marker,tag=fcmd_team,team=fcmd_red]").size() == 1, "team= matches a marker on the team");
            check(select(r, "@e[type=marker,tag=fcmd_team,team=!fcmd_red]").isEmpty(), "team=! excludes the marker on the team");
            check(select(r, "@e[type=marker,tag=fcmd_team,team=!fcmd_blue]").size() == 1, "team=!other matches the marker");
            check(selectorError("@e[team=!fcmd_a,team=fcmd_b]").equals("argument.entity.options.inapplicable"),
                "a positive team after a negative one is inapplicable");
            check(selectorError("@e[team=!fcmd_a,team=!fcmd_b]").isEmpty(), "negative teams may repeat");
            with(ParityConfig.NATIVE_SELECTOR_OPTIONS, false, () ->
                check(select(r, "@e[type=marker,tag=fcmd_team,team=fcmd_red]").isEmpty(), "switch off: 1.21.1 never matches a marker"));
        } finally {
            scoreboard.removePlayerTeam(team);
            marker.discard();
        }
        helper.succeed();
    }

    // ---- FIN-SERVER-02 ----

    @GameTest(template = T)
    public static void fcmd_selector_type_rules(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        killTagged(r, "fcmd_type");
        check(selectorError("@e[type=!minecraft:zombie,type=#minecraft:skeletons]").isEmpty(), "a tag after a negated type parses");
        check(selectorError("@e[type=!#minecraft:raiders,type=#minecraft:skeletons]").isEmpty(), "a tag after a negated tag parses");
        check(selectorError("@a[type=minecraft:player]").isEmpty(), "@a takes a type option");
        check(selectorError("@e[type=#minecraft:skeletons,type=minecraft:zombie]").equals("argument.entity.options.inapplicable"),
            "a positive type after a tag is inapplicable");
        check(selectorError("@e[type=#minecraft:skeletons,type=#minecraft:skeletons]").equals("argument.entity.options.inapplicable"),
            "the same tag twice is inapplicable");
        check(selectorError("@e[type=!#minecraft:raiders,type=!#minecraft:raiders]").equals("argument.entity.options.inapplicable"),
            "the same negated tag twice is inapplicable");
        check(selectorError("@e[type=minecraft:zombie,type=!minecraft:husk]").equals("argument.entity.options.inapplicable"),
            "nothing after a positive type");
        Entity skeleton = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(1, 2, 1));
        Entity stray = helper.spawnWithNoFreeWill(EntityType.STRAY, new BlockPos(2, 2, 1));
        skeleton.addTag("fcmd_type");
        stray.addTag("fcmd_type");
        try {
            List<? extends Entity> found = select(r, "@e[tag=fcmd_type,type=!minecraft:stray,type=#minecraft:skeletons]");
            check(found.size() == 1 && found.get(0) == skeleton, "negated stray then the skeletons tag finds only the skeleton, got " + found.size());
        } finally {
            skeleton.discard();
            stray.discard();
        }
        helper.succeed();
    }

    // ---- FIN-SERVER-03 ----

    @GameTest(template = T)
    public static void fcmd_item_argument_runtime_validation(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        BlockPos pos = chest(helper, ItemStack.EMPTY);
        String bad = "item replace block " + xyz(pos) + " container.0 with minecraft:stone[minecraft:max_stack_size=64,minecraft:max_damage=10]";
        check(r.parses(bad), "a damageable stackable item parses (validated only when the command runs)");
        String key = r.fails(bad);
        check(key.equals("arguments.item.malformed"), "running it fails with arguments.item.malformed, got " + key);
        check(r.ok("item replace block " + xyz(pos) + " container.0 with minecraft:stone[minecraft:max_stack_size=16]") == 1, "a valid item still works");
        with(ParityConfig.NATIVE_ITEM_ARGUMENT_VALIDATION, false, () -> check(!r.parses(bad), "switch off: 1.21.1 rejects it at parse time"));
        helper.succeed();
    }

    // ---- FIN-SERVER-04 ----

    @GameTest(template = T)
    public static void fcmd_item_predicate_component_exists(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        BlockPos pos = chest(helper, new ItemStack(Items.BREAD));
        String cmd = "execute if items block " + xyz(pos) + " container.* *[minecraft:food~{}]";
        check(r.parses(cmd), "a component id after ~ parses");
        check(r.ok(cmd) == 1, "bread has the food component");
        chest(helper, new ItemStack(Items.STONE));
        r.error(cmd);
        with(ParityConfig.NATIVE_ITEM_PREDICATE_ARGUMENT, false, () -> check(!r.parses(cmd), "switch off: 1.21.1 knows only predicate types"));
        helper.succeed();
    }

    // ---- FIN-SERVER-05 ----

    @GameTest(template = T)
    public static void fcmd_style_argument_snbt(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        r.quiet("scoreboard objectives remove fcmd_style");
        try {
            r.ok("scoreboard objectives add fcmd_style dummy");
            r.ok("scoreboard objectives modify fcmd_style numberformat styled {color:'red',bold:true}");
            Objective objective = scoreboard.getObjective("fcmd_style");
            Style style = objective.numberFormat().format(3).getStyle();
            check(TextColor.fromLegacyFormat(ChatFormatting.RED).equals(style.getColor()) && style.isBold(), "SNBT style is red and bold, got " + style);
            r.ok("scoreboard objectives modify fcmd_style numberformat styled {\"color\":\"blue\"}");
            check(TextColor.fromLegacyFormat(ChatFormatting.BLUE).equals(scoreboard.getObjective("fcmd_style").numberFormat().format(3).getStyle().getColor()),
                "JSON still parses as SNBT");
        } finally {
            r.quiet("scoreboard objectives remove fcmd_style");
        }
        helper.succeed();
    }

    // ---- FIN-SERVER-06 ----

    @GameTest(template = T)
    public static void fcmd_resolved_command_text(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        killTagged(r, "fcmd_text");
        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        r.quiet("scoreboard objectives remove fcmd_text");
        r.quiet("team remove fcmd_text");
        Marker marker = helper.spawn(EntityType.MARKER, new BlockPos(1, 2, 1));
        marker.addTag("fcmd_text");
        marker.setCustomName(Component.literal("FcmdMarker"));
        try {
            r.ok("scoreboard objectives add fcmd_text dummy {\"selector\":\"@e[tag=fcmd_text]\"}");
            String name = scoreboard.getObjective("fcmd_text").getDisplayName().getString();
            check(name.contains("FcmdMarker"), "objective name resolved to the marker's name, got " + name);
            r.ok("team add fcmd_text");
            r.ok("team modify fcmd_text prefix {\"selector\":\"@e[tag=fcmd_text]\"}");
            String prefix = scoreboard.getPlayerTeam("fcmd_text").getPlayerPrefix().getString();
            check(prefix.contains("FcmdMarker"), "team prefix resolved to the marker's name, got " + prefix);
            with(ParityConfig.NATIVE_RESOLVED_COMMAND_TEXT, false, () -> {
                r.ok("scoreboard objectives modify fcmd_text displayname {\"selector\":\"@e[tag=fcmd_text]\"}");
                String raw = scoreboard.getObjective("fcmd_text").getDisplayName().getString();
                check(raw.contains("@e[tag=fcmd_text]"), "switch off: 1.21.1 stores the raw selector, got " + raw);
            });
        } finally {
            r.quiet("scoreboard objectives remove fcmd_text");
            r.quiet("team remove fcmd_text");
            marker.discard();
        }
        helper.succeed();
    }

    // ---- FIN-SERVER-07 ----

    @GameTest(template = T)
    public static void fcmd_playsound_same_dimension(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel nether = server.getLevel(Level.NETHER);
        check(nether != null, "the test server has a nether");
        Vec3 here = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        ServerPlayer home = FcmdRunner.player(helper, "fcmd_psA");
        ServerPlayer away = FcmdRunner.player(helper, "fcmd_psB");
        try {
            home.teleportTo(helper.getLevel(), here.x, here.y, here.z, 0.0F, 0.0F);
            away.teleportTo(nether, here.x, 70.0, here.z, 0.0F, 0.0F);
            check(away.level() == nether && home.level() == helper.getLevel(), "one player in each dimension");
            home.addTag("fcmd_ps");
            away.addTag("fcmd_ps");
            FcmdRunner r = new FcmdRunner(helper);
            int count = r.ok("playsound minecraft:block.note_block.harp master @a[tag=fcmd_ps] "
                + String.format(Locale.ROOT, "%.2f %.2f %.2f", here.x, here.y, here.z) + " 1 1 1");
            check(count == 1, "only the player in the source's dimension hears it, got " + count);
            List<Object[]> single = r.args("commands.playsound.success.single");
            check(single.size() == 1 && single.get(0)[1] instanceof Component c && c.getString().equals("fcmd_psA"),
                "the feedback names the player who heard it");
        } finally {
            FcmdRunner.remove(helper, home);
            FcmdRunner.remove(helper, away);
        }
        helper.succeed();
    }

    // ---- FIN-SERVER-08 ----

    @GameTest(template = T)
    public static void fcmd_loaded_block_pos_given_level(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        check(nether != null, "the test server has a nether");
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        nether.getChunk(base.getX() >> 4, base.getZ() >> 4);
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.register(Commands.literal("fcmdpos").then(Commands.argument("pos", BlockPosArgument.blockPos())
            .executes(c -> BlockPosArgument.getLoadedBlockPos(c, nether, "pos").getY())));
        FcmdRunner r = new FcmdRunner(helper);
        try {
            int y = dispatcher.execute("fcmdpos " + base.getX() + " 100 " + base.getZ(), r.source());
            check(y == 100, "a nether position inside the nether's height is accepted");
        } catch (CommandSyntaxException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("y=100 in the nether failed: " + e.getMessage());
        }
        String key;
        try {
            dispatcher.execute("fcmdpos " + base.getX() + " 300 " + base.getZ(), r.source());
            key = "";
        } catch (CommandSyntaxException e) {
            key = FcmdRunner.key(e);
        }
        check(key.equals("argument.pos.outofworld"), "y=300 is above the nether (checked in the given level, not the overworld source), got '" + key + "'");
        helper.succeed();
    }

    // ---- FIN-SERVER-09 ----

    @GameTest(template = T)
    public static void fcmd_op_names_each_player(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer a = FcmdRunner.player(helper, "fcmd_opA");
        ServerPlayer b = FcmdRunner.player(helper, "fcmd_opB");
        try {
            a.addTag("fcmd_op");
            b.addTag("fcmd_op");
            FcmdRunner r = new FcmdRunner(helper);
            check(r.ok("op @a[tag=fcmd_op]") == 2, "two players made operators");
            Set<String> named = new HashSet<>();
            for (Object[] args : r.args("commands.op.success")) {
                named.add(String.valueOf(args[0]));
            }
            check(named.equals(Set.of("fcmd_opA", "fcmd_opB")), "/op names each player, got " + named);
            r.messages.clear();
            check(r.ok("deop @a[tag=fcmd_op]") == 2, "two players deopped");
            named.clear();
            for (Object[] args : r.args("commands.deop.success")) {
                named.add(String.valueOf(args[0]));
            }
            check(named.equals(Set.of("fcmd_opA", "fcmd_opB")), "/deop names each player, got " + named);
        } finally {
            server.getPlayerList().deop(a.getGameProfile());
            server.getPlayerList().deop(b.getGameProfile());
            FcmdRunner.remove(helper, a);
            FcmdRunner.remove(helper, b);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void fcmd_difficulty_and_enchant_errors(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        Difficulty current = helper.getLevel().getServer().getWorldData().getDifficulty();
        CommandSyntaxException e = r.error("difficulty " + current.getKey());
        Object[] args = FcmdRunner.args(e);
        check(FcmdRunner.key(e).equals("commands.difficulty.failure") && args.length == 1
                && FcmdRunner.key(args[0]).equals("options.difficulty." + current.getKey()),
            "the error names the translated difficulty");

        killTagged(r, "fcmd_enchant");
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.addTag("fcmd_enchant");
        try {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.set(DataComponents.CUSTOM_NAME, Component.literal("FcmdBlade"));
            zombie.setItemSlot(EquipmentSlot.MAINHAND, sword);
            CommandSyntaxException en = r.error("enchant " + zombie.getStringUUID() + " minecraft:protection");
            Object[] enArgs = FcmdRunner.args(en);
            check(FcmdRunner.key(en).equals("commands.enchant.failed.incompatible") && enArgs.length == 1 && "FcmdBlade".equals(enArgs[0]),
                "the incompatible error names the custom name, got " + (enArgs.length > 0 ? enArgs[0] : "nothing"));
        } finally {
            zombie.discard();
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void fcmd_tick_numbers_root_locale(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        Locale previous = Locale.getDefault();
        List<String> report;
        try {
            Locale.setDefault(Locale.forLanguageTag("pt-BR"));
            r.ok("tick query");
            MinecraftServer server = helper.getLevel().getServer();
            try (LogCapture capture = new LogCapture(MinecraftServer.class.getName())) {
                server.tickRateManager().requestGameToSprint(1);
                server.tickRateManager().stopSprinting();
                synchronized (capture.lines) {
                    report = List.copyOf(capture.lines);
                }
            }
        } finally {
            Locale.setDefault(previous);
        }
        int numbers = 0;
        for (Component m : r.messages) {
            if (m.getContents() instanceof TranslatableContents t) {
                for (Object arg : t.getArgs()) {
                    if (arg instanceof String s && s.matches("-?[0-9]+[.,][0-9]+")) {
                        check(s.contains("."), "/tick query writes " + s + " with a comma on a pt-BR JVM");
                        numbers++;
                    }
                }
            }
        }
        check(numbers > 0, "tick query reported decimal numbers");
        String line = report.stream().filter(s -> s.contains("ms per tick")).findFirst().orElse("");
        check(line.matches(".*[0-9]\\.[0-9]{2} ms per tick.*"), "the sprint report uses a dot on a pt-BR JVM, got '" + line + "' from " + report);
        helper.succeed();
    }

    @GameTest(template = T)
    public static void fcmd_nbt_path_empty_key(GameTestHelper helper) {
        FcmdRunner r = new FcmdRunner(helper);
        String cmd = "data get storage vbparity:fcmd_test \"\"";
        check(!r.parses(cmd), "an empty quoted key does not parse");
        check(r.fails(cmd).equals("arguments.nbtpath.node.invalid"), "the error is an invalid node");
        with(ParityConfig.NATIVE_COMMAND_MESSAGES, false, () -> check(r.parses(cmd), "switch off: 1.21.1 accepts the empty key"));
        helper.succeed();
    }

    // ---- FIN-SERVER-24 (and 09 item 2) ----

    @GameTest(template = T)
    public static void fcmd_ban_default_reason(GameTestHelper helper) {
        GameProfile plain = new GameProfile(UUID.randomUUID(), "fcmd_banA");
        GameProfile given = new GameProfile(UUID.randomUUID(), "fcmd_banB");
        Path file;
        try {
            file = Files.createTempFile("vbp-fcmd-bans", ".json");
            UserBanList list = new UserBanList(file.toFile());
            list.add(new UserBanListEntry(plain));
            list.add(new UserBanListEntry(given, null, "test", null, "Griefing"));
            JsonArray saved = JsonParser.parseString(Files.readString(file)).getAsJsonArray();
            for (int i = 0; i < saved.size(); i++) {
                JsonObject entry = saved.get(i).getAsJsonObject();
                String name = entry.get("name").getAsString();
                if (name.equals("fcmd_banA")) {
                    check(!entry.has("reason"), "a ban without a reason is saved without one: " + entry);
                } else {
                    check("Griefing".equals(entry.get("reason").getAsString()), "a given reason is saved");
                }
            }
            UserBanList loaded = new UserBanList(file.toFile());
            loaded.load();
            UserBanListEntry back = loaded.get(plain);
            check(back != null && NativeBans.isDefault(back), "reloaded entry has no reason");
            check(FcmdRunner.key(NativeBans.reasonMessage(back)).equals(NativeBans.DEFAULT_REASON_KEY), "its message is the translated default");
            check(!NativeBans.isDefault(loaded.get(given)), "the given reason is kept");
            Files.deleteIfExists(file);
        } catch (java.io.IOException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("ban list file: " + e);
        }

        MinecraftServer server = helper.getLevel().getServer();
        GameProfile kicked = new GameProfile(UUID.randomUUID(), "fcmd_banC");
        FcmdRunner r = new FcmdRunner(helper);
        String ip = "10.255.255.2";
        r.quiet("pardon-ip " + ip);
        try {
            server.getPlayerList().getBans().add(new UserBanListEntry(kicked));
            Component kick = server.getPlayerList().canPlayerLogin(new InetSocketAddress("10.255.255.1", 1), kicked);
            check(kick != null && kick.getContents() instanceof TranslatableContents t && t.getKey().equals("multiplayer.disconnect.banned.reason")
                    && FcmdRunner.key(t.getArgs()[0]).equals(NativeBans.DEFAULT_REASON_KEY),
                "the kick screen shows the translated default reason");
            r.ok("ban-ip " + ip);
            List<Object[]> success = r.args("commands.banip.success");
            check(success.size() == 1 && FcmdRunner.key(success.get(0)[1]).equals(NativeBans.DEFAULT_REASON_KEY), "/ban-ip shows the translated default reason");
            r.ok("banlist ips");
            check(r.args("commands.banlist.entry").stream().anyMatch(a -> FcmdRunner.key(a[2]).equals(NativeBans.DEFAULT_REASON_KEY)),
                "/banlist shows the translated default reason");
        } finally {
            server.getPlayerList().getBans().remove(kicked);
            r.quiet("pardon-ip " + ip);
        }
        helper.succeed();
    }
}
