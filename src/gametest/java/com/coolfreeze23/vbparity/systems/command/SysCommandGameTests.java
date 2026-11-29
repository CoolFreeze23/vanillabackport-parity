package com.coolfreeze23.vbparity.systems.command;

import static com.coolfreeze23.vbparity.systems.command.CommandRunner.check;
import static com.coolfreeze23.vbparity.systems.command.CommandRunner.with;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogNetwork;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.PublishCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** vanilla-systems commands: SYS-20 new commands, SYS-24..27, SYS-33. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public final class SysCommandGameTests {
    private static final String T = "mayhem_small";

    private SysCommandGameTests() {
    }

    private static Zombie zombie(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        zombie.setNoAi(true);
        zombie.setYRot(0.0F);
        zombie.setXRot(0.0F);
        zombie.setYHeadRot(0.0F);
        return zombie;
    }

    private static Marker marker(GameTestHelper helper) {
        return helper.spawn(EntityType.MARKER, new BlockPos(3, 2, 3));
    }

    /** A selector for one mock player (a UUID is not a player-only selector). */
    private static String sel(ServerPlayer player) {
        String tag = "vbp_" + player.getStringUUID().substring(0, 8);
        player.addTag(tag);
        return "@a[tag=" + tag + ",limit=1]";
    }

    private static void remove(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    // ---- SYS-20 ----

    @GameTest(template = T)
    public static void sys_cmd_rotate(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        Zombie z = zombie(helper);
        String id = z.getStringUUID();
        check(r.ok("rotate " + id + " 90 45") == 1, "rotate returns 1");
        check(z.getYRot() == 90.0F && z.getXRot() == 45.0F && z.getYHeadRot() == 90.0F,
            "absolute rotation 90 45, got " + z.getYRot() + " " + z.getXRot() + " head " + z.getYHeadRot());
        check(r.saw("commands.rotate.success"), "rotate success message");
        r.ok("rotate " + id + " 10 120");
        check(z.getXRot() == 90.0F, "pitch is clamped to 90, got " + z.getXRot());
        // Relative: ~ is relative to the command source's rotation (0, 0), as native.
        r.ok("rotate " + id + " ~15 ~-20");
        check(z.getYRot() == 15.0F && z.getXRot() == -20.0F, "relative rotation 15 -20, got " + z.getYRot() + " " + z.getXRot());
        Vec3 east = z.getEyePosition().add(10, 0, 0);
        r.ok(String.format(java.util.Locale.ROOT, "rotate %s facing %.3f %.3f %.3f", id, east.x, east.y, east.z));
        check(Math.abs(net.minecraft.util.Mth.wrapDegrees(z.getYRot()) + 90.0F) < 0.01F, "facing east is yaw -90, got " + z.getYRot());
        with(ParityConfig.NATIVE_COMMANDS, false, () ->
            check(CommandRunner.unknownCommand(r.fails("rotate " + id + " 0 0")), "with native_commands off rotate is unknown"));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_cmd_swing(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        Zombie z = zombie(helper);
        check(r.ok("swing " + z.getStringUUID() + " offhand") == 1, "swing returns the living count");
        check(z.swinging && z.swingingArm == net.minecraft.world.InteractionHand.OFF_HAND, "zombie swings its off hand");
        check(r.saw("commands.swing.success.single"), "single swing message");
        Marker m = marker(helper);
        check(r.fails("swing " + m.getStringUUID()).equals("commands.swing.failed.notliving"), "a marker cannot swing");
        with(ParityConfig.NATIVE_COMMANDS, false, () ->
            check(CommandRunner.unknownCommand(r.fails("swing " + z.getStringUUID())), "with native_commands off swing is unknown"));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_cmd_stopwatch(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        MinecraftServer server = helper.getLevel().getServer();
        String id = "vbparity:sys_cmd_" + Long.toHexString(helper.getLevel().getGameTime());
        check(r.ok("stopwatch create " + id) == 1, "create returns 1");
        check(r.fails("stopwatch create " + id).equals("commands.stopwatch.already_exists"), "a second create fails");
        StopwatchCommand.Stopwatches watches = StopwatchCommand.stopwatches(server);
        // Back-date the watch by 2.5 s.
        net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(id);
        watches.update(rl, s -> new StopwatchCommand.Stopwatch(s.creationTime() - 2500L, 0L));
        int seconds = r.ok("stopwatch query " + id);
        check(seconds == 2, "query returns whole seconds (2), got " + seconds);
        int scaled = r.ok("stopwatch query " + id + " 1000");
        check(scaled >= 2500 && scaled < 3500, "query scale 1000 gives milliseconds, got " + scaled);
        check(r.ok("execute if stopwatch " + id + " 2..") == 1, "execute if stopwatch 2.. passes");
        check(r.fails("execute if stopwatch " + id + " ..1").equals("commands.execute.conditional.fail"), "execute if stopwatch ..1 fails");
        check(r.ok("execute unless stopwatch " + id + " ..1") == 1, "execute unless stopwatch ..1 passes");
        CompoundTag saved = watches.save(new CompoundTag(), server.registryAccess());
        check(saved.getCompound("stopwatches").getLong(id) >= 2500L, "saved data keeps the elapsed milliseconds: " + saved);
        check(r.ok("stopwatch restart " + id) == 1 && r.ok("stopwatch query " + id) == 0, "restart starts from 0");
        check(r.ok("stopwatch remove " + id) == 1, "remove returns 1");
        check(r.fails("stopwatch query " + id).equals("commands.stopwatch.does_not_exist"), "query of a removed watch fails");
        check(r.fails("execute if stopwatch " + id + " 0..").equals("commands.stopwatch.does_not_exist"), "execute on a missing watch fails");
        with(ParityConfig.NATIVE_COMMANDS, false, () -> {
            check(CommandRunner.unknownCommand(r.fails("stopwatch create " + id)), "with native_commands off stopwatch is unknown");
            check(CommandRunner.unknownCommand(r.fails("execute if stopwatch " + id + " 0..")), "with native_commands off execute if stopwatch is unknown");
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_cmd_version(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        check(r.ok("version") == 1, "version returns 1");
        for (String key : new String[]{"commands.version.header", "commands.version.id", "commands.version.name", "commands.version.data",
            "commands.version.series", "commands.version.protocol", "commands.version.build_time", "commands.version.pack.resource",
            "commands.version.pack.data"}) {
            check(r.saw(key), "version prints " + key);
        }
        check(r.saw("commands.version.stable.yes") || r.saw("commands.version.stable.no"), "version prints stable");
        check(r.messages.size() == 10, "version prints 10 lines, got " + r.messages.size());
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_cmd_attribute_base_reset(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        Zombie z = zombie(helper);
        String id = z.getStringUUID();
        r.ok("attribute " + id + " minecraft:generic.armor base set 7");
        check(z.getAttributeBaseValue(Attributes.ARMOR) == 7.0, "armor base set to 7");
        check(r.ok("attribute " + id + " minecraft:generic.armor base reset") == 1, "reset returns 1");
        check(z.getAttributeBaseValue(Attributes.ARMOR) == 2.0, "zombie armor resets to its default 2, got " + z.getAttributeBaseValue(Attributes.ARMOR));
        check(r.saw("commands.attribute.base_value.reset.success"), "reset message");
        check(r.fails("attribute " + id + " minecraft:generic.flying_speed base reset").equals("commands.attribute.failed.no_attribute"),
            "an attribute the zombie does not have fails");
        with(ParityConfig.NATIVE_COMMANDS, false, () ->
            check(CommandRunner.unknownCommand(r.fails("attribute " + id + " minecraft:generic.armor base reset")), "with the switch off reset is unknown"));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_cmd_datapack_create(GameTestHelper helper) throws Exception {
        CommandRunner r = new CommandRunner(helper);
        MinecraftServer server = helper.getLevel().getServer();
        String name = "vbp-sys-cmd-" + Long.toHexString(System.nanoTime());
        Path dir = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(name);
        try {
            check(r.ok("datapack create " + name + " \"Test pack\"") == 1, "create returns 1");
            check(Files.isDirectory(dir.resolve("data")), "the pack has a data folder");
            String meta = Files.readString(dir.resolve("pack.mcmeta"));
            var json = JsonParser.parseString(meta).getAsJsonObject().getAsJsonObject("pack");
            check(json.get("description").getAsString().equals("Test pack"), "description is written: " + meta);
            check(json.get("pack_format").getAsInt() == net.minecraft.SharedConstants.getCurrentVersion()
                .getPackVersion(net.minecraft.server.packs.PackType.SERVER_DATA), "pack format of this game: " + meta);
            check(r.fails("datapack create " + name + " \"x\"").equals("commands.datapack.create.already_exists"), "second create fails");
            check(r.fails("datapack create \"Bad Name\" \"x\"").equals("commands.datapack.create.invalid_name"), "invalid characters fail");
            check(r.fails("datapack create con \"x\"").equals("commands.datapack.create.invalid_full_name"), "reserved names fail");
        } finally {
            if (Files.exists(dir)) {
                try (var walk = Files.walk(dir)) {
                    walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
                }
            }
        }
        with(ParityConfig.NATIVE_COMMANDS, false, () ->
            check(CommandRunner.unknownCommand(r.fails("datapack create " + name + " \"x\"")), "with the switch off datapack create is unknown"));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_cmd_fetchprofile_entity(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            check(r.ok("fetchprofile entity " + player.getStringUUID()) == 1, "fetchprofile entity returns 1");
            check(r.saw("commands.fetchprofile.entity.success"), "entity profile message");
            check(r.saw("commands.fetchprofile.give_item") && r.saw("commands.fetchprofile.copy_component"), "profile actions");
            Marker m = marker(helper);
            check(r.fails("fetchprofile entity " + m.getStringUUID()).equals("commands.fetchprofile.no_profile"), "a marker has no profile");
        } finally {
            remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_cmd_dialog(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        MinecraftServer server = helper.getLevel().getServer();
        Registry<Dialog> registry = server.registryAccess().registryOrThrow(Dialog.REGISTRY);
        check(registry.containsKey(Dialog.SERVER_LINKS) && registry.containsKey(Dialog.CUSTOM_OPTIONS) && registry.containsKey(Dialog.QUICK_ACTIONS_DIALOG),
            "the native dialogs load: " + registry.keySet());
        check(registry.getTag(Dialog.PAUSE_SCREEN_ADDITIONS).isPresent() && registry.getTag(Dialog.QUICK_ACTIONS).isPresent(), "the dialog tags load");
        check(registry.get(Dialog.SERVER_LINKS) instanceof Dialog.ServerLinksDialog links && links.columns() == 1 && links.buttonWidth() == 310,
            "server_links is a 1-column server_links dialog with 310 wide buttons");
        RegistryOps<com.google.gson.JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        // Every type decodes from its native JSON.
        String[] samples = {
            "{type:'minecraft:notice',title:'Hi',body:{type:'minecraft:plain_message',contents:'text'}}",
            "{type:'confirmation',title:'Sure?',yes:{label:'Yes',action:{type:'run_command',command:'say yes'}},no:{label:'No'}}",
            "{type:'multi_action',title:'Pick',columns:3,actions:[{label:'A',action:{type:'dynamic/run_command',template:'say $(name)'}},"
                + "{label:'B',action:{type:'dynamic/custom',id:'vbparity:b'}}],inputs:[{type:'text',key:'name',label:'Name'},"
                + "{type:'boolean',key:'flag',label:'Flag'},{type:'number_range',key:'n',label:'N',start:0,end:10,step:1},"
                + "{type:'single_option',key:'o',label:'O',options:['a',{id:'b',initial:true}]}]}",
            "{type:'server_links',title:'Links'}",
            "{type:'dialog_list',title:'List',dialogs:['minecraft:server_links'],exit_action:{label:'Back'}}",
            "{type:'notice',title:'Item',body:[{type:'item',item:'minecraft:diamond'},{type:'item',item:{id:'minecraft:stick',count:3}}]}",
            "{type:'notice',title:'Open',action:{label:'Go',action:{type:'open_url',url:'https://minecraft.net'}}}",
            "{type:'notice',title:'Show',action:{label:'Go',action:{type:'show_dialog',dialog:'minecraft:server_links'}}}",
        };
        for (String sample : samples) {
            var parsed = Dialog.DIRECT_CODEC.parse(ops, JsonParser.parseString(sample));
            check(parsed.isSuccess(), "dialog decodes: " + sample + " -> " + parsed.error().map(e -> e.message()).orElse(""));
        }
        check(Dialog.DIRECT_CODEC.parse(ops, JsonParser.parseString("{type:'notice',title:'x',after_action:'none'}")).isError(),
            "a pausing dialog with after_action none is rejected, as native");
        check(Dialog.DIRECT_CODEC.parse(ops, JsonParser.parseString("{type:'multi_action',title:'x',actions:[]}")).isError(),
            "multi_action needs actions");
        check(Dialog.DIRECT_CODEC.parse(ops, JsonParser.parseString(
                "{type:'notice',title:'x',action:{label:'a',action:{type:'dynamic/run_command',template:'say none'}}}")).isError(),
            "a command template without variables is rejected, as native");
        check(Dialog.DIRECT_CODEC.parse(ops, JsonParser.parseString(
                "{type:'notice',title:'x',action:{label:'a',action:{type:'open_url',url:'file:///etc'}}}")).isError(),
            "an open_url action needs http or https");
        // Network form: references and tags are inlined, and the client side decodes it without the registry.
        Dialog customOptions = registry.get(Dialog.CUSTOM_OPTIONS);
        Optional<Tag> encoded = DialogNetwork.encode(customOptions, server.registryAccess());
        check(encoded.isPresent(), "custom_options encodes for the network");
        check(DialogNetwork.decode(encoded.get(), server.registryAccess()).isSuccess(), "the network form decodes");
        Dialog show = Dialog.DIRECT_CODEC.parse(ops, JsonParser.parseString(samples[7])).getOrThrow();
        Tag showTag = DialogNetwork.encode(show, server.registryAccess()).orElseThrow();
        check(showTag.toString().contains("server_links") && showTag.toString().contains("menu.server_links.title"),
            "the show_dialog target is inlined: " + showTag);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            check(r.ok("dialog show " + sel(player) + " minecraft:server_links") == 1, "dialog show returns the player count");
            check(r.saw("commands.dialog.show.single"), "dialog show message");
            check(r.ok("dialog show " + sel(player) + " {type:'notice',title:'Inline'}") == 1, "an inline dialog works");
            check(r.ok("dialog clear " + sel(player)) == 1 && r.saw("commands.dialog.clear.single"), "dialog clear");
            with(ParityConfig.NATIVE_DIALOGS, false, () ->
                check(CommandRunner.unknownCommand(r.fails("dialog clear " + sel(player))), "with native_dialogs off dialog is unknown"));
        } finally {
            remove(helper, player);
        }
        helper.succeed();
    }

    // ---- SYS-24 ----

    @GameTest(template = T)
    public static void sys_cmd_team_color(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        String name = "vbp_tc_" + Long.toHexString(System.nanoTime() & 0xffffff);
        r.ok("team add " + name);
        PlayerTeam team = helper.getLevel().getScoreboard().getPlayerTeam(name);
        try {
            check(r.fails("team modify " + name + " color bold").equals("argument.color.invalid"), "a format code is not a team colour");
            check(r.fails("team modify " + name + " color reset").equals("commands.team.option.color.unchanged"), "reset of no colour fails");
            r.ok("team modify " + name + " color red");
            check(team.getColor() == ChatFormatting.RED, "red is set");
            check(r.ok("team modify " + name + " color reset") == 0, "reset returns 0");
            check(team.getColor() == ChatFormatting.RESET && r.saw("commands.team.option.color.clear.success"), "reset clears with the native message");
            with(ParityConfig.NATIVE_TEAM_COLOR, false, () -> {
                r.messages.clear();
                r.ok("team modify " + name + " color red");
                r.ok("team modify " + name + " color reset");
                check(team.getColor() == ChatFormatting.RESET && r.saw("commands.team.option.color.success")
                    && !r.saw("commands.team.option.color.clear.success"), "with the switch off 1.21.1 reports reset as a colour");
            });
        } finally {
            helper.getLevel().getScoreboard().removePlayerTeam(team);
        }
        helper.succeed();
    }

    // ---- SYS-25 ----

    @GameTest(template = T)
    public static void sys_cmd_setworldspawn_rotation(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        BlockPos oldPos = overworld.getSharedSpawnPos();
        float oldAngle = overworld.getSharedSpawnAngle();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            CommandRunner r = new CommandRunner(helper).in(overworld, Vec3.atCenterOf(oldPos));
            check(r.ok("setworldspawn " + oldPos.getX() + " " + oldPos.getY() + " " + oldPos.getZ() + " 90 -10") == 1, "setworldspawn with rotation");
            WorldSpawn.RespawnData data = WorldSpawn.get(server);
            check(data.dimension().equals(Level.OVERWORLD) && data.yaw() == 90.0F && data.pitch() == -10.0F,
                "respawn data overworld yaw 90 pitch -10, got " + data);
            check(overworld.getSharedSpawnAngle() == 90.0F, "the 1.21.1 level data gets the yaw");
            DimensionTransition t = player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
            check(t.yRot() == 90.0F && t.xRot() == -10.0F, "respawn at world spawn uses yaw 90 pitch -10, got " + t.yRot() + " " + t.xRot());

            ServerLevel nether = server.getLevel(Level.NETHER);
            check(nether != null, "the test server has a nether");
            CommandRunner rn = new CommandRunner(helper).in(nether, new Vec3(0.5, 70, 0.5));
            check(rn.ok("setworldspawn 0 70 0 45 0") == 1, "setworldspawn works in the nether");
            check(rn.saw("commands.setworldspawn.success"), "success message in the nether");
            check(WorldSpawn.get(server).dimension().equals(Level.NETHER) && WorldSpawn.level(server) == nether, "the world spawn is in the nether");
            DimensionTransition tn = player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
            check(tn.newLevel() == nether && tn.yRot() == 45.0F, "respawn goes to the nether world spawn, got " + tn.newLevel().dimension());

            // Re-setting the same overworld spawn changes nothing; a real change replaces the whole respawn data.
            overworld.setDefaultSpawnPos(overworld.getSharedSpawnPos(), overworld.getSharedSpawnAngle());
            check(WorldSpawn.get(server).dimension().equals(Level.NETHER), "an unchanged setDefaultSpawnPos keeps the respawn data");
            overworld.setDefaultSpawnPos(oldPos.east(), oldAngle);
            check(WorldSpawn.get(server).dimension().equals(Level.OVERWORLD) && WorldSpawn.get(server).pitch() == 0.0F,
                "setDefaultSpawnPos resets dimension and pitch");

            with(ParityConfig.NATIVE_SPAWN_ROTATION, false, () -> {
                check(CommandRunner.unknownCommand(r.fails("setworldspawn " + oldPos.getX() + " " + oldPos.getY() + " " + oldPos.getZ() + " 90 -10")),
                    "with the switch off two angles do not parse");
                check(rn.ok("setworldspawn 0 70 0 45") == 0 && rn.saw("commands.setworldspawn.failure.not_overworld"),
                    "with the switch off the nether is refused");
            });
            check(WorldSpawn.isUnderSpawnProtection(new WorldSpawn.RespawnData(Level.NETHER, BlockPos.ZERO, 0, 0), nether, new BlockPos(5, 0, 5),
                false, false, 16), "spawn protection follows the respawn dimension");
            check(!WorldSpawn.isUnderSpawnProtection(new WorldSpawn.RespawnData(Level.NETHER, BlockPos.ZERO, 0, 0), overworld, new BlockPos(5, 0, 5),
                false, false, 16), "no spawn protection in another dimension");
        } finally {
            overworld.setDefaultSpawnPos(oldPos, oldAngle);
            remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_cmd_spawnpoint_rotation(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
            String p = pos.getX() + " " + pos.getY() + " " + pos.getZ();
            check(r.ok("spawnpoint " + sel(player) + " " + p + " 405 120") == 1, "spawnpoint with rotation");
            check(player.getRespawnPosition().equals(pos) && player.getRespawnAngle() == 45.0F && player.isRespawnForced(),
                "yaw is wrapped to 45 and the point is forced, got " + player.getRespawnAngle());
            check(RespawnPitch.get(player) == 90.0F, "pitch is clamped to 90, got " + RespawnPitch.get(player));
            check(r.saw("commands.spawnpoint.success.single"), "spawnpoint message");
            CompoundTag tag = new CompoundTag();
            player.addAdditionalSaveData(tag);
            check(tag.getFloat("SpawnPitch") == 90.0F && tag.getFloat("SpawnAngle") == 45.0F, "the pitch is saved: " + tag.getFloat("SpawnPitch"));
            DimensionTransition t = player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
            check(t.xRot() == 90.0F && t.yRot() == 45.0F, "respawn applies yaw and pitch, got " + t.yRot() + " " + t.xRot());
            player.setRespawnPosition(Level.OVERWORLD, pos, 10.0F, true, false);
            check(RespawnPitch.get(player) == 0.0F, "any other spawn setter gives pitch 0");
            with(ParityConfig.NATIVE_SPAWN_ROTATION, false, () ->
                check(CommandRunner.unknownCommand(r.fails("spawnpoint " + sel(player) + " " + p + " 10 20")),
                    "with the switch off two angles do not parse"));
        } finally {
            remove(helper, player);
        }
        helper.succeed();
    }

    // ---- SYS-26 ----

    @GameTest(template = T)
    public static void sys_cmd_schedule_macro(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        check(r.fails("schedule function vbparity:sys_cmd_macro 5t").equals("commands.schedule.macro"), "a macro function cannot be scheduled");
        check(r.fails("schedule function vbparity:sys_cmd_macro 0t").equals("commands.schedule.same_tick"), "the same-tick check still comes first");
        r.ok("schedule function vbparity:sys_cmd_plain 100000t");
        r.ok("schedule clear vbparity:sys_cmd_plain");
        with(ParityConfig.NATIVE_SCHEDULE_MACRO, false, () -> {
            r.ok("schedule function vbparity:sys_cmd_macro 100000t");
            r.ok("schedule clear vbparity:sys_cmd_macro");
        });
        helper.succeed();
    }

    // ---- SYS-27 ----

    @GameTest(template = T)
    public static void sys_cmd_gamemode_default(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        GameType oldDefault = server.getDefaultGameType();
        try {
            NativeCommands.testOwner = player;
            server.setDefaultGameType(GameType.SURVIVAL);
            r.ok("gamemode adventure " + sel(player));
            check(server.getDefaultGameType() == GameType.ADVENTURE, "the host's /gamemode sets the default game mode");
            with(ParityConfig.NATIVE_GAMEMODE_DEFAULT, false, () -> {
                r.ok("gamemode survival " + sel(player));
                check(server.getDefaultGameType() == GameType.ADVENTURE, "with the switch off the default stays");
            });
        } finally {
            NativeCommands.testOwner = null;
            server.setDefaultGameType(oldDefault);
            remove(helper, player);
        }
        helper.succeed();
    }

    // ---- SYS-33 ----

    @GameTest(template = T)
    public static void sys_cmd_messages(GameTestHelper helper) {
        CommandRunner r = new CommandRunner(helper);
        BlockPos air = helper.absolutePos(new BlockPos(3, 3, 3));
        String a = air.getX() + " " + air.getY() + " " + air.getZ();
        check(r.fails("loot spawn " + a + " mine " + a).equals("commands.drop.no_loot_table.block"), "a block without a loot table fails");
        Marker m = marker(helper);
        check(r.fails("loot spawn " + a + " kill " + m.getStringUUID()).equals("commands.drop.no_loot_table.entity"), "native entity key");
        int old = helper.getLevel().getServer().getPlayerIdleTimeout();
        try {
            r.ok("setidletimeout 0");
            check(r.saw("commands.setidletimeout.success.disabled"), "idle timeout 0 is reported as disabled");
        } finally {
            helper.getLevel().getServer().setPlayerIdleTimeout(old);
        }
        check(CommandRunner.key(PublishCommand.getSuccessMessage(25565)).equals("commands.publish.started.lan"), "publish message");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.SPECTATOR);
            check(r.fails("spectate " + m.getStringUUID() + " " + sel(player)).equals("commands.spectate.cannot_spectate"),
                "a marker cannot be spectated");
            with(ParityConfig.NATIVE_COMMAND_MESSAGES, false, () -> {
                check(r.ok("spectate " + m.getStringUUID() + " " + sel(player)) == 1, "with the switch off 1.21.1 spectates it");
                player.setCamera(null);
                r.ok("loot spawn " + a + " mine " + a);
                check(r.fails("loot spawn " + a + " kill " + m.getStringUUID()).equals("commands.drop.no_loot_table"), "1.21.1 entity key");
            });
        } finally {
            remove(helper, player);
        }
        helper.succeed();
    }
}
