package com.coolfreeze23.vbparity.systems.text;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** SYS-28 (text components) and SYS-29 (SNBT grammar). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SysTextGameTests {
    private static final String T = "misc_platform";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R with(ModConfigSpec.BooleanValue sw, boolean on, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(on);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    private interface Parse {
        Tag run() throws CommandSyntaxException;
    }

    private static Tag tag(String snbt) {
        try {
            return NativeSnbt.parseFully(snbt);
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("'" + snbt + "' did not parse: " + e.getMessage());
        }
    }

    private static CommandSyntaxException fails(String what, Parse parse) {
        try {
            Tag result = parse.run();
            throw new GameTestAssertException(what + " parsed as " + result);
        } catch (CommandSyntaxException e) {
            return e;
        }
    }

    private static String key(CommandSyntaxException e) {
        return e.getRawMessage() instanceof Component c && c.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(e.getRawMessage());
    }

    private static void eq(Object expected, Object actual, String what) {
        check(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    private static CommandSourceStack source(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        return server.createCommandSourceStack().withLevel(helper.getLevel()).withPosition(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))))
            .withPermission(4).withSuppressedOutput();
    }

    private static int run(GameTestHelper helper, String command) {
        try {
            return helper.getLevel().getServer().getCommands().getDispatcher().execute(command, source(helper));
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("'" + command + "' failed: " + e.getMessage());
        }
    }

    private static String abs(GameTestHelper helper, int x, int y, int z) {
        BlockPos p = helper.absolutePos(new BlockPos(x, y, z));
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    private static Entity tagged(GameTestHelper helper, String tag) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16);
        List<Entity> found = helper.getLevel().getEntities((Entity) null, box, e -> e.getTags().contains(tag));
        check(found.size() == 1, "expected one entity tagged " + tag + ", found " + found.size());
        return found.get(0);
    }

    private static <T> DynamicOps<T> registryOps(GameTestHelper helper, DynamicOps<T> ops) {
        return helper.getLevel().registryAccess().createSerializationContext(ops);
    }

    private static Component json(GameTestHelper helper, String json) {
        return ComponentSerialization.CODEC.parse(registryOps(helper, JsonOps.INSTANCE), JsonParser.parseString(json)).getOrThrow(GameTestAssertException::new);
    }

    // ---------------------------------------------------------------- SYS-29

    @GameTest(template = T)
    public static void sys_text_snbt_numbers(GameTestHelper helper) {
        eq(IntTag.valueOf(255), tag("0xFF"), "0xFF");
        eq(IntTag.valueOf(5), tag("0b101"), "0b101");
        eq(IntTag.valueOf(1000), tag("1_000"), "1_000");
        eq(ByteTag.valueOf((byte) -1), tag("255ub"), "255ub");
        eq(ByteTag.valueOf((byte) -5), tag("-5sb"), "-5sb");
        eq(ByteTag.valueOf((byte) -1), tag("0xFFub"), "0xFFub");
        eq(IntTag.valueOf(-1), tag("0xFFFFFFFF"), "0xFFFFFFFF");
        eq(ShortTag.valueOf((short) 127), tag("0x7Fs"), "0x7Fs");
        eq(LongTag.valueOf(1), tag("1L"), "1L");
        eq(ByteTag.valueOf((byte) 0), tag("0b"), "0b");
        eq(IntTag.valueOf(0), tag("0"), "0");
        eq(DoubleTag.valueOf(1000.0), tag("1e3"), "1e3");
        eq(DoubleTag.valueOf(0.5), tag(".5"), ".5");
        eq(FloatTag.valueOf(1.5F), tag("1.5f"), "1.5f");
        eq(DoubleTag.valueOf(1.0), tag("1."), "1.");
        eq(ByteTag.ONE, tag("true"), "true");
        eq(new IntArrayTag(new int[]{1, 2, 3}), tag("[I;1b,2s,3]"), "[I;1b,2s,3]");
        eq(new ByteArrayTag(new byte[]{1, 2}), tag("[B;1,2]"), "[B;1,2]");
        eq(new LongArrayTag(new long[]{1, 2}), tag("[L;1,2b]"), "[L;1,2b]");
        eq(StringTag.valueOf("e5"), tag("e5"), "e5");
        // Values the current game rejects but 1.21.1 read as strings.
        fails("01", () -> NativeSnbt.parseFully("01"));
        fails("1abc", () -> NativeSnbt.parseFully("1abc"));
        fails("-abc", () -> NativeSnbt.parseFully("-abc"));
        fails("3000000000", () -> NativeSnbt.parseFully("3000000000"));
        fails("-0x1", () -> NativeSnbt.parseFully("-0x1"));
        fails("1_", () -> NativeSnbt.parseFully("1_"));
        fails("[B;1L]", () -> NativeSnbt.parseFully("[B;1L]"));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_snbt_mixed_list(GameTestHelper helper) {
        Tag parsed = tag("[1,\"a\",{b:2}]");
        check(parsed instanceof ListTag, "not a list: " + parsed);
        ListTag list = (ListTag) parsed;
        eq(3, list.size(), "size");
        eq((int) Tag.TAG_COMPOUND, (int) list.getElementType(), "element type");
        CompoundTag first = new CompoundTag();
        first.putInt("", 1);
        eq(first, list.get(0), "wrapped int");
        CompoundTag third = new CompoundTag();
        third.putInt("b", 2);
        eq(third, list.get(2), "plain compound");
        List<Tag> unwrapped = NbtOps.INSTANCE.getStream(list).getOrThrow().toList();
        eq(IntTag.valueOf(1), unwrapped.get(0), "unwrapped int");
        eq(StringTag.valueOf("a"), unwrapped.get(1), "unwrapped string");
        // Through a real command: a marker keeps its data compound as given.
        run(helper, "summon minecraft:marker " + abs(helper, 1, 2, 1) + " {Tags:[\"vbp_mixed\"],data:{l:[1,\"a\"],h:0x10}}");
        CompoundTag data = tagged(helper, "vbp_mixed").saveWithoutId(new CompoundTag()).getCompound("data");
        eq(IntTag.valueOf(16), data.get("h"), "hex in /summon");
        eq(2, data.getList("l", Tag.TAG_COMPOUND).size(), "mixed list in /summon");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_snbt_builtins(GameTestHelper helper) {
        eq(ByteTag.ONE, tag("bool(1)"), "bool(1)");
        eq(ByteTag.ZERO, tag("bool(0.0)"), "bool(0.0)");
        eq(ByteTag.ONE, tag("bool(true)"), "bool(true)");
        UUID uuid = UUID.fromString("f81d4fae-7dec-11d0-a765-00a0c91e6bf6");
        eq(new IntArrayTag(UUIDUtil.uuidToIntArray(uuid)), tag("uuid(\"f81d4fae-7dec-11d0-a765-00a0c91e6bf6\")"), "uuid()");
        eq("snbt.parser.expected_number_or_boolean", key(fails("bool(\"x\")", () -> NativeSnbt.parseFully("bool(\"x\")"))), "bool error");
        eq("snbt.parser.expected_string_uuid", key(fails("uuid(\"bad\")", () -> NativeSnbt.parseFully("uuid(\"bad\")"))), "uuid error");
        eq("snbt.parser.no_such_operation", key(fails("foo(1)", () -> NativeSnbt.parseFully("foo(1)"))), "unknown operation");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_snbt_escapes(GameTestHelper helper) {
        eq(StringTag.valueOf("a\nb\tA\u00e9b x\\'\""), tag("\"a\\nb\\tA\\u00e9\\N{LATIN SMALL LETTER B}\\sx\\\\'\\\"\""), "double-quoted escapes");
        eq(StringTag.valueOf("it's \"q\""), tag("'it\\'s \"q\"'"), "single-quoted");
        eq(StringTag.valueOf("\uD83D\uDE00"), tag("\"\\U0001F600\""), "8-digit escape");
        eq("snbt.parser.invalid_codepoint", key(fails("bad code point", () -> NativeSnbt.parseFully("\"\\UFFFFFFFF\""))), "code point error");
        eq("snbt.parser.invalid_character_name", key(fails("bad name", () -> NativeSnbt.parseFully("\"\\N{NOT A REAL NAME}\""))), "name error");
        fails("unknown escape", () -> NativeSnbt.parseFully("\"\\q\""));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_snbt_entry_points(GameTestHelper helper) {
        try {
            CompoundTag parsed = TagParser.parseTag("{a:0xFF,b:[1,\"x\"],c:bool(1)}");
            eq(IntTag.valueOf(255), parsed.get("a"), "parseTag hex");
            eq(ByteTag.ONE, parsed.get("c"), "parseTag bool()");
            Tag value = new TagParser(new StringReader("0b11 rest")).readValue();
            eq(IntTag.valueOf(3), value, "readValue");
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("entry point failed: " + e.getMessage());
        }
        eq("argument.nbt.trailing", key(fails("trailing", () -> TagParser.parseTag("{a:1} x"))), "trailing data");
        eq("argument.nbt.expected.compound", key(fails("not a compound", () -> TagParser.parseTag("[1]"))), "expected compound");
        // The string codec used by custom_data.
        CompoundTag fromCodec = TagParser.AS_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("\"{n:1_0s}\"")).getOrThrow(GameTestAssertException::new);
        eq(ShortTag.valueOf((short) 10), fromCodec.get("n"), "AS_CODEC");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_snbt_printer(GameTestHelper helper) {
        eq("\"a\\nb\"", StringTag.valueOf("a\nb").toString(), "control character escape");
        CompoundTag keys = new CompoundTag();
        keys.putInt("1a", 1);
        keys.putInt("true", 2);
        keys.putInt("a1", 3);
        eq("{\"1a\":1,a1:3,\"true\":2}", keys.toString(), "key quoting");
        // It reads back to the same tag.
        eq(keys, tag(keys.toString()), "round trip");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_snbt_commands(GameTestHelper helper) {
        run(helper, "summon minecraft:armor_stand " + abs(helper, 1, 2, 1) + " {Tags:[\"vbp_snbt\"],Fire:0x10s,NoGravity:bool(1),Invisible:1_0b}");
        Entity stand = tagged(helper, "vbp_snbt");
        eq(16, stand.getRemainingFireTicks(), "Fire from 0x10s");
        check(stand.isNoGravity(), "NoGravity from bool(1)");
        check(stand.isInvisible(), "Invisible from 1_0b");
        run(helper, "data merge entity " + stand.getStringUUID() + " {Silent:bool(1)}");
        check(stand.isSilent(), "/data merge with bool(1)");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_snbt_switch_off(GameTestHelper helper) {
        with(ParityConfig.NATIVE_SNBT, false, () -> {
            try {
                CompoundTag old = TagParser.parseTag("{a:0xFF,b:1e3}");
                eq(StringTag.valueOf("0xFF"), old.get("a"), "1.21.1 hex");
                eq(StringTag.valueOf("1e3"), old.get("b"), "1.21.1 exponent");
            } catch (CommandSyntaxException e) {
                throw new GameTestAssertException("1.21.1 parse failed: " + e.getMessage());
            }
            eq("argument.nbt.list.mixed", key(fails("1.21.1 mixed list", () -> TagParser.parseTag("{a:[1,\"x\"]}"))), "1.21.1 mixed list");
            eq("\"a\nb\"", StringTag.valueOf("a\nb").toString(), "1.21.1 printer");
            return null;
        });
        helper.succeed();
    }

    // ---------------------------------------------------------------- SYS-28

    @GameTest(template = T)
    public static void sys_text_click_event_keys(GameTestHelper helper) {
        ClickEvent run = json(helper, "{\"text\":\"x\",\"click_event\":{\"action\":\"run_command\",\"command\":\"say hi\"}}").getStyle().getClickEvent();
        check(run != null && run.getAction() == ClickEvent.Action.RUN_COMMAND && run.getValue().equals("/say hi"), "run_command: " + run);
        ClickEvent both = json(helper, "{\"text\":\"x\",\"clickEvent\":{\"action\":\"suggest_command\",\"value\":\"/a\"},"
            + "\"click_event\":{\"action\":\"copy_to_clipboard\",\"value\":\"b\"}}").getStyle().getClickEvent();
        check(both != null && both.getAction() == ClickEvent.Action.COPY_TO_CLIPBOARD && both.getValue().equals("b"), "native key wins: " + both);
        ClickEvent page = json(helper, "{\"text\":\"x\",\"click_event\":{\"action\":\"change_page\",\"page\":3}}").getStyle().getClickEvent();
        check(page != null && page.getAction() == ClickEvent.Action.CHANGE_PAGE && page.getValue().equals("3"), "change_page: " + page);
        ClickEvent url = json(helper, "{\"text\":\"x\",\"click_event\":{\"action\":\"open_url\",\"url\":\"https://example.com\"}}").getStyle().getClickEvent();
        check(url != null && url.getAction() == ClickEvent.Action.OPEN_URL && url.getValue().equals("https://example.com"), "open_url: " + url);
        DataResult<Component> file = ComponentSerialization.CODEC.parse(registryOps(helper, JsonOps.INSTANCE),
            JsonParser.parseString("{\"text\":\"x\",\"click_event\":{\"action\":\"open_file\",\"path\":\"a\"}}"));
        check(file.error().isPresent(), "open_file must be refused");
        // custom and show_dialog round-trip with the current game's key.
        Component custom = json(helper, "{\"text\":\"x\",\"click_event\":{\"action\":\"custom\",\"id\":\"vbp:test\",\"payload\":{a:1}}}");
        check(custom.getStyle().getClickEvent() instanceof NativeClickEvent n && n.kind() == NativeClickEvent.Kind.CUSTOM
            && n.id().equals(ResourceLocation.parse("vbp:test")) && n.payload().isPresent(), "custom: " + custom.getStyle().getClickEvent());
        JsonObject encoded = ComponentSerialization.CODEC.encodeStart(registryOps(helper, JsonOps.INSTANCE), custom).getOrThrow().getAsJsonObject();
        check(encoded.has("click_event") && !encoded.has("clickEvent"), "custom encodes as click_event: " + encoded);
        eq(custom, json(helper, encoded.toString()), "custom round trip");
        Component dialog = json(helper, "{\"text\":\"x\",\"click_event\":{\"action\":\"show_dialog\",\"dialog\":\"minecraft:server_links\"}}");
        check(dialog.getStyle().getClickEvent() instanceof NativeClickEvent n && n.kind() == NativeClickEvent.Kind.SHOW_DIALOG
            && StringTag.valueOf("minecraft:server_links").equals(n.dialog()), "show_dialog: " + dialog.getStyle().getClickEvent());
        // The same keys in NBT form.
        Component nbt = ComponentSerialization.CODEC.parse(registryOps(helper, NbtOps.INSTANCE),
            tag("{text:\"x\",click_event:{action:\"suggest_command\",command:\"/tp\"}}")).getOrThrow(GameTestAssertException::new);
        check(nbt.getStyle().getClickEvent() != null && nbt.getStyle().getClickEvent().getValue().equals("/tp"), "NBT click_event");
        // Switch off: the 1.21.1 codec ignores the key.
        with(ParityConfig.NATIVE_TEXT_COMPONENTS, false, () -> {
            check(json(helper, "{\"text\":\"x\",\"click_event\":{\"action\":\"run_command\",\"command\":\"say hi\"}}").getStyle().getClickEvent() == null,
                "switch off still reads click_event");
            return null;
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_hover_event_keys(GameTestHelper helper) {
        HoverEvent text = json(helper, "{\"text\":\"x\",\"hover_event\":{\"action\":\"show_text\",\"value\":{\"text\":\"tip\"}}}").getStyle().getHoverEvent();
        check(text != null && text.getValue(HoverEvent.Action.SHOW_TEXT) != null && text.getValue(HoverEvent.Action.SHOW_TEXT).getString().equals("tip"),
            "show_text: " + text);
        HoverEvent item = json(helper, "{\"text\":\"x\",\"hover_event\":{\"action\":\"show_item\",\"id\":\"minecraft:diamond\",\"count\":3}}").getStyle()
            .getHoverEvent();
        ItemStack stack = item == null || item.getValue(HoverEvent.Action.SHOW_ITEM) == null ? ItemStack.EMPTY
            : item.getValue(HoverEvent.Action.SHOW_ITEM).getItemStack();
        check(stack.is(Items.DIAMOND) && stack.getCount() == 3, "show_item: " + stack);
        HoverEvent entity = json(helper, "{\"text\":\"x\",\"hover_event\":{\"action\":\"show_entity\",\"id\":\"minecraft:pig\","
            + "\"uuid\":\"f81d4fae-7dec-11d0-a765-00a0c91e6bf6\",\"name\":\"Bob\"}}").getStyle().getHoverEvent();
        HoverEvent.EntityTooltipInfo info = entity == null ? null : entity.getValue(HoverEvent.Action.SHOW_ENTITY);
        check(info != null && info.type == EntityType.PIG && info.id.equals(UUID.fromString("f81d4fae-7dec-11d0-a765-00a0c91e6bf6"))
            && info.name.map(Component::getString).orElse("").equals("Bob"), "show_entity");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_shadow_color(GameTestHelper helper) {
        Component c = json(helper, "{\"text\":\"x\",\"shadow_color\":-16777216}");
        eq(-16777216, NativeShadow.get(c.getStyle()), "int shadow_color");
        Component list = json(helper, "{\"text\":\"x\",\"shadow_color\":[1.0,0.0,0.0,0.5]}");
        eq(net.minecraft.util.FastColor.ARGB32.colorFromFloat(0.5F, 1.0F, 0.0F, 0.0F), NativeShadow.get(list.getStyle()), "float list shadow_color");
        Style bold = c.getStyle().withBold(true);
        eq(-16777216, NativeShadow.get(bold), "withBold keeps the shadow");
        eq(-16777216, NativeShadow.get(Style.EMPTY.withColor(ChatFormatting.RED).applyTo(c.getStyle())), "applyTo takes the other's shadow");
        check(NativeShadow.get(Style.EMPTY) == null, "Style.EMPTY must never get a shadow");
        check(!c.getStyle().equals(Style.EMPTY), "a shadow-only style is not empty");
        check(!c.equals(Component.literal("x")), "shadow is part of equality");
        JsonElement encoded = ComponentSerialization.CODEC.encodeStart(registryOps(helper, JsonOps.INSTANCE), c).getOrThrow();
        check(encoded.isJsonObject() && encoded.getAsJsonObject().get("shadow_color").getAsInt() == -16777216, "shadow_color written: " + encoded);
        eq(c, json(helper, encoded.toString()), "shadow round trip");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_component_argument_snbt(GameTestHelper helper) {
        CommandBuildContext context = CommandBuildContext.simple(helper.getLevel().registryAccess(), helper.getLevel().enabledFeatures());
        ComponentArgument argument = ComponentArgument.textComponent(context);
        try {
            Component snbt = argument.parse(new StringReader("{text:'hi',color:red,bold:1b}"));
            eq("hi", snbt.getString(), "SNBT text");
            eq(TextColor.fromLegacyFormat(ChatFormatting.RED), snbt.getStyle().getColor(), "SNBT colour");
            check(snbt.getStyle().isBold(), "SNBT bold from 1b");
            Component jsonForm = argument.parse(new StringReader("{\"text\":\"a\",\"extra\":[\"b\"]}"));
            eq("ab", jsonForm.getString(), "JSON form");
            Component plain = argument.parse(new StringReader("'hello world'"));
            eq("hello world", plain.getString(), "single-quoted string");
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("component argument failed: " + e.getMessage());
        }
        run(helper, "tellraw @a {text:\"hi\",click_event:{action:\"run_command\",command:\"say x\"}}");
        with(ParityConfig.NATIVE_TEXT_COMPONENTS, false, () -> {
            fails("1.21.1 JSON-only argument", () -> {
                argument.parse(new StringReader("{text:'hi',bold:1b}"));
                return StringTag.valueOf("parsed");
            });
            return null;
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_item_component_nbt(GameTestHelper helper) {
        CommandBuildContext context = CommandBuildContext.simple(helper.getLevel().registryAccess(), helper.getLevel().enabledFeatures());
        try {
            ItemStack named = ItemArgument.item(context).parse(new StringReader("stick[custom_name={text:\"Bob\",color:\"red\"},lore=[{text:\"a\"},\"b c\"]]"))
                .createItemStack(1, false);
            Component name = named.get(DataComponents.CUSTOM_NAME);
            check(name != null && name.getString().equals("Bob") && TextColor.fromLegacyFormat(ChatFormatting.RED).equals(name.getStyle().getColor()),
                "custom_name in component form: " + name);
            List<Component> lore = named.get(DataComponents.LORE).lines();
            check(lore.size() == 2 && lore.get(0).getString().equals("a") && lore.get(1).getString().equals("b c"), "lore: " + lore);
            ItemStack literal = ItemArgument.item(context).parse(new StringReader("stick[custom_name=\"Hello World\"]")).createItemStack(1, false);
            eq("Hello World", literal.get(DataComponents.CUSTOM_NAME).getString(), "plain string is literal text");
            ItemStack legacy = ItemArgument.item(context).parse(new StringReader("stick[custom_name='{\"text\":\"Old\"}']")).createItemStack(1, false);
            eq("Old", legacy.get(DataComponents.CUSTOM_NAME).getString(), "1.21.1 JSON string still read");
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("item parse failed: " + e.getMessage());
        }
        with(ParityConfig.NATIVE_TEXT_COMPONENTS, false, () -> {
            fails("1.21.1 component-form custom_name", () -> {
                ItemArgument.item(context).parse(new StringReader("stick[custom_name={text:\"Bob\"}]"));
                return StringTag.valueOf("parsed");
            });
            return null;
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_entity_name_nbt(GameTestHelper helper) {
        run(helper, "summon minecraft:armor_stand " + abs(helper, 1, 2, 1) + " {Tags:[\"vbp_name\"],NoGravity:1b,CustomName:{text:\"Bob\",color:\"red\"}}");
        Entity stand = tagged(helper, "vbp_name");
        Component name = stand.getCustomName();
        check(name != null && name.getString().equals("Bob") && TextColor.fromLegacyFormat(ChatFormatting.RED).equals(name.getStyle().getColor()),
            "entity CustomName in component form: " + name);
        run(helper, "data merge entity " + stand.getStringUUID() + " {CustomName:\"Bob Smith\"}");
        eq("Bob Smith", stand.getCustomName() == null ? "" : stand.getCustomName().getString(), "plain-string CustomName");
        run(helper, "summon minecraft:text_display " + abs(helper, 1, 2, 1) + " {Tags:[\"vbp_text\"],text:{text:\"hi\",bold:true}}");
        String text = tagged(helper, "vbp_text").saveWithoutId(new CompoundTag()).getString("text");
        check(text.contains("hi") && text.contains("bold"), "text display text: " + text);
        String chest = abs(helper, 1, 2, 1);
        run(helper, "setblock " + chest + " minecraft:chest");
        run(helper, "data merge block " + chest + " {CustomName:{text:\"Box\"}}");
        BaseContainerBlockEntity be = (BaseContainerBlockEntity) helper.getBlockEntity(new BlockPos(1, 2, 1));
        check(be.getCustomName() != null && be.getCustomName().getString().equals("Box"), "block entity CustomName: " + be.getCustomName());
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_text_sign_native_click(GameTestHelper helper) {
        String pos = abs(helper, 1, 2, 1);
        run(helper, "setblock " + pos + " minecraft:oak_sign");
        run(helper, "data merge block " + pos + " {front_text:{messages:[{text:\"a\",click_event:{action:\"custom\",id:\"vbp:sign\"}},\"\",\"\",\"\"]}}");
        SignBlockEntity sign = (SignBlockEntity) helper.getBlockEntity(new BlockPos(1, 2, 1));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<ResourceLocation> seen = new ArrayList<>();
        NativeClickHooks.CustomClickHandler previous = NativeClickHooks.setCustomClickHandler((server, id, payload) -> seen.add(id));
        try {
            boolean executed = sign.executeClickCommandsIfPresent(player, helper.getLevel(), sign.getBlockPos(), true);
            check(executed, "a custom click line counts as an executed click");
            eq(List.of(ResourceLocation.parse("vbp:sign")), seen, "custom click handled");
            seen.clear();
            boolean off = with(ParityConfig.NATIVE_TEXT_COMPONENTS, false,
                () -> sign.executeClickCommandsIfPresent(player, helper.getLevel(), sign.getBlockPos(), true));
            check(!off && seen.isEmpty(), "switch off: 1.21.1 only runs run_command lines");
        } finally {
            NativeClickHooks.setCustomClickHandler(previous);
        }
        helper.succeed();
    }
}
