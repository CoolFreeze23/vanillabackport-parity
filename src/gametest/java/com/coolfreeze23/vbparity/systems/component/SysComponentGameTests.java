package com.coolfreeze23.vbparity.systems.component;

import com.blackgear.vanillabackport.common.api.modules.mob_variant.VariantDataHolder;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.cow.CowVariants;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.StringReader;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.armortrim.TrimMaterials;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native 26.2 data components (SYS-31): registration with native codecs and their behaviour on 1.21.1. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SysComponentGameTests {
    private static final String T = "mayhem_small";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R with(boolean on, Supplier<R> body) {
        boolean previous = ParityConfig.NATIVE_COMPONENTS.get();
        ParityConfig.NATIVE_COMPONENTS.set(on);
        try {
            return body.get();
        } finally {
            ParityConfig.NATIVE_COMPONENTS.set(previous);
        }
    }

    static ItemStack parse(GameTestHelper helper, String input) {
        try {
            ItemParser.ItemResult result = new ItemParser(helper.getLevel().registryAccess()).parse(new StringReader(input));
            return new ItemStack(result.item(), 1, result.components());
        } catch (Exception e) {
            throw new GameTestAssertException("could not parse " + input + ": " + e.getMessage());
        }
    }

    static ServerPlayer survivalPlayer(GameTestHelper helper, Vec3 relativePos) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "comp-test"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(relativePos);
        player.teleportTo(level, pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    static void remove(ServerPlayer player) {
        if (!player.isRemoved()) {
            player.server.getPlayerList().remove(player);
        }
    }

    // --- registration and codecs ---

    private static final List<String> NATIVE_IDS = List.of("tooltip_display", "consumable", "use_remainder", "use_cooldown",
        "damage_resistant", "weapon", "enchantable", "equippable", "repairable", "glider", "tooltip_style", "death_protection",
        "blocks_attacks", "potion_duration_scale", "provides_trim_material", "provides_banner_patterns", "break_sound", "item_model",
        "dye", "sulfur_cube_content", "villager/variant", "wolf/variant", "wolf/sound_variant", "wolf/collar", "fox/variant",
        "salmon/size", "parrot/variant", "tropical_fish/pattern", "tropical_fish/base_color", "tropical_fish/pattern_color",
        "mooshroom/variant", "rabbit/variant", "pig/variant", "pig/sound_variant", "cow/variant", "cow/sound_variant",
        "chicken/variant", "chicken/sound_variant", "zombie_nautilus/variant", "frog/variant", "horse/variant", "painting/variant",
        "llama/variant", "axolotl/variant", "cat/variant", "cat/sound_variant", "cat/collar", "sheep/color", "shulker/color",
        "additional_trade_cost");

    @GameTest(template = T)
    public static void sys_comp_native_ids_registered(GameTestHelper helper) {
        for (String id : NATIVE_IDS) {
            check(BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.withDefaultNamespace(id)) != null, "minecraft:" + id + " is not registered");
        }
        check(NativeComponents.CONSUME_EFFECT_TYPES.containsKey(ResourceLocation.withDefaultNamespace("teleport_randomly")),
            "consume effect type teleport_randomly missing");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_native_item_syntax_parses(GameTestHelper helper) {
        String[] inputs = {
            "diamond[consumable={}]",
            "stick[consumable={consume_seconds:0.5,animation:\"drink\",sound:\"entity.generic.drink\",has_consume_particles:false,"
                + "on_consume_effects:[{type:\"apply_effects\",effects:[{id:\"speed\",duration:100}],probability:0.5},"
                + "{type:\"remove_effects\",effects:\"poison\"},{type:\"clear_all_effects\"},{type:\"teleport_randomly\",diameter:8},"
                + "{type:\"play_sound\",sound:\"entity.player.burp\"}]}]",
            "stick[equippable={slot:\"head\",equip_sound:\"item.armor.equip_gold\",asset_id:\"gold\",camera_overlay:\"misc/pumpkinblur\","
                + "allowed_entities:\"#skeletons\",dispensable:false,swappable:false,damage_on_hurt:false,equip_on_interact:true,can_be_sheared:true}]",
            "saddle[equippable={slot:\"saddle\"}]",
            "stick[tooltip_display={hide_tooltip:true,hidden_components:[\"enchantments\",\"lore\"]}]",
            "cow_spawn_egg[cow/variant=\"warm\",cow/sound_variant=\"moody\"]",
            "totem_of_undying[death_protection={death_effects:[{type:\"clear_all_effects\"}]}]",
            "stick[weapon={item_damage_per_attack:3,disable_blocking_for_seconds:2}]",
            "stick[blocks_attacks={block_delay_seconds:0.25,disable_cooldown_scale:1,damage_reductions:[{horizontal_blocking_angle:90,"
                + "type:\"#is_projectile\",base:0,factor:1}],item_damage:{threshold:3,base:1,factor:1},bypassed_by:\"#bypasses_shield\","
                + "block_sound:\"item.shield.block\",disabled_sound:\"item.shield.break\"}]",
            "stick[use_remainder={id:\"bowl\"},use_cooldown={seconds:1.5,cooldown_group:\"my:group\"},damage_resistant={types:\"#is_fire\"}]",
            "stick[enchantable={value:10},repairable={items:\"#planks\"},glider={},tooltip_style=\"my:style\",item_model=\"diamond\"]",
            "stick[break_sound=\"item.shield.break\",potion_duration_scale=0.25,provides_trim_material=\"gold\","
                + "provides_banner_patterns=\"#pattern_item/globe\",dye=\"red\"]",
            "tropical_fish_bucket[tropical_fish/pattern=\"kob\",tropical_fish/base_color=\"red\",tropical_fish/pattern_color=\"blue\","
                + "axolotl/variant=\"blue\",salmon/size=\"large\"]",
            "stick[villager/variant=\"desert\",wolf/variant=\"ashen\",wolf/collar=\"red\",fox/variant=\"snow\",parrot/variant=\"blue\","
                + "mooshroom/variant=\"brown\",rabbit/variant=\"evil\",horse/variant=\"creamy\",llama/variant=\"gray\",cat/variant=\"black\","
                + "cat/collar=\"blue\",sheep/color=\"pink\",shulker/color=\"lime\",frog/variant=\"cold\",pig/variant=\"warm\","
                + "zombie_nautilus/variant=\"warm\",painting/variant=\"kebab\"]",
            "stick[tool={rules:[],can_destroy_blocks_in_creative:false}]",
            "stick[attribute_modifiers=[{type:\"generic.armor\",id:\"my:a\",amount:1,operation:\"add_value\",display:{type:\"hidden\"}}]]"
        };
        for (String input : inputs) {
            ItemStack stack = parse(helper, input);
            // Round-trip through the save codec.
            RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
            Tag saved = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow(e -> new GameTestAssertException("save failed for " + input + ": " + e));
            ItemStack back = ItemStack.CODEC.parse(ops, saved).getOrThrow(e -> new GameTestAssertException("reload failed for " + input + ": " + e));
            check(ItemStack.isSameItemSameComponents(stack, back), "round trip changed " + input);
        }
        ItemStack tool = parse(helper, "stick[tool={rules:[],can_destroy_blocks_in_creative:false}]");
        RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        ItemStack toolBack = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, tool).getOrThrow()).getOrThrow();
        Tool t = toolBack.get(DataComponents.TOOL);
        check(t != null && !ComponentExtras.canDestroyBlocksInCreative(t), "tool can_destroy_blocks_in_creative:false was lost on save");
        ItemStack attr = parse(helper, "stick[attribute_modifiers=[{type:\"generic.armor\",id:\"my:a\",amount:1,operation:\"add_value\",display:{type:\"hidden\"}}]]");
        ItemStack attrBack = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, attr).getOrThrow()).getOrThrow();
        check(ComponentExtras.display(attrBack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().get(0).modifier()).type()
            == AttributeDisplay.Type.HIDDEN, "attribute modifier display was lost on save");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_loot_table_with_native_components_loads(GameTestHelper helper) {
        String json = "{\"pools\":[{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:item\",\"name\":\"minecraft:stick\",\"functions\":[{"
            + "\"function\":\"minecraft:set_components\",\"components\":{\"minecraft:consumable\":{\"consume_seconds\":1},"
            + "\"minecraft:equippable\":{\"slot\":\"head\"},\"minecraft:tooltip_display\":{\"hide_tooltip\":true}}}]}]}]}";
        RegistryOps<com.google.gson.JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var result = LootTable.DIRECT_CODEC.parse(ops, JsonParser.parseString(json));
        check(result.isSuccess(), "loot table with native components failed: " + result.error().map(Object::toString).orElse(""));
        helper.succeed();
    }

    // --- consumable, use_remainder, use_cooldown ---

    @GameTest(template = T)
    public static void sys_comp_consumable_consumes(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            ItemStack stack = parse(helper, "stick[consumable={consume_seconds:0,on_consume_effects:[{type:\"apply_effects\",effects:[{id:\"speed\",duration:200}]}]}]");
            stack.setCount(2);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            InteractionResultHolder<ItemStack> result = with(true, () -> stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
            check(result.getResult().consumesAction(), "instant consumable was not used");
            check(stack.getCount() == 1, "instant consumable did not shrink (count " + stack.getCount() + ")");
            check(player.hasEffect(MobEffects.MOVEMENT_SPEED), "on_consume_effects did not apply speed");

            ItemStack slow = parse(helper, "stick[consumable={}]");
            check(with(true, () -> slow.getUseDuration(player)) == 32, "consume_seconds 1.6 is not 32 ticks");
            check(with(true, () -> slow.getUseAnimation()) == UseAnim.EAT, "default consumable animation is not eat");
            ItemStack drink = parse(helper, "stick[consumable={animation:\"drink\"}]");
            check(with(true, () -> drink.getUseAnimation()) == UseAnim.DRINK, "drink animation not used");

            // Switch off: the stick is a plain stick again.
            ItemStack off = parse(helper, "stick[consumable={consume_seconds:0}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, off);
            InteractionResultHolder<ItemStack> offResult = with(false, () -> off.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
            check(!offResult.getResult().consumesAction() && off.getCount() == 1, "switch off: the consumable stick was still consumed");
            check(with(false, () -> off.getUseDuration(player)) == 0, "switch off: use duration changed");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_consumable_food_and_finish(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            player.getFoodData().setFoodLevel(5);
            ItemStack stack = parse(helper, "stick[consumable={},food={nutrition:4,saturation:1}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            with(true, () -> stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
            check(player.isUsingItem(), "food consumable did not start being used");
            ItemStack result = with(true, () -> stack.finishUsingItem(helper.getLevel(), player));
            check(player.getFoodData().getFoodLevel() == 9, "food listener did not feed (food " + player.getFoodData().getFoodLevel() + ")");
            check(result.isEmpty(), "eaten stick was not used up");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_use_remainder_and_cooldown(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            ItemStack stack = parse(helper, "stick[consumable={consume_seconds:0},use_remainder={id:\"bowl\"},use_cooldown={seconds:2}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            InteractionResultHolder<ItemStack> result = with(true, () -> stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
            check(result.getObject().is(Items.BOWL), "use_remainder did not turn the used stick into a bowl (" + result.getObject() + ")");
            check(player.getCooldowns().isOnCooldown(Items.STICK), "use_cooldown did not start a cooldown");
            check(Math.abs(player.getCooldowns().getCooldownPercent(Items.STICK, 0.0F) - 1.0F) < 0.001F, "cooldown is not fresh");

            ItemStack grouped = parse(helper, "stick[use_cooldown={seconds:2,cooldown_group:\"vbp:test\"}]");
            com.coolfreeze23.vbparity.systems.component.type.CooldownGroups.addCooldown(player, grouped, 40);
            check(com.coolfreeze23.vbparity.systems.component.type.CooldownGroups.isOnCooldown(player, grouped), "grouped cooldown not tracked");
            check(!com.coolfreeze23.vbparity.systems.component.type.CooldownGroups.isOnCooldown(player, new ItemStack(Items.APPLE)),
                "grouped cooldown leaked to other items");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    // --- death_protection ---

    @GameTest(template = T)
    public static void sys_comp_death_protection(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setItemInHand(InteractionHand.MAIN_HAND, parse(helper,
            "stick[death_protection={death_effects:[{type:\"apply_effects\",effects:[{id:\"glowing\",duration:100}]}]}]"));
        with(true, () -> zombie.hurt(zombie.damageSources().generic(), 1000.0F));
        check(zombie.isAlive() && zombie.getHealth() == 1.0F, "death_protection stick did not save the zombie");
        check(zombie.hasEffect(MobEffects.GLOWING), "death effects were not applied");
        check(zombie.getMainHandItem().isEmpty(), "the protecting item was not used up");

        Zombie plain = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 1));
        plain.setItemInHand(InteractionHand.MAIN_HAND, parse(helper, "totem_of_undying[!death_protection]"));
        with(true, () -> plain.hurt(plain.damageSources().generic(), 1000.0F));
        check(plain.isDeadOrDying(), "a totem without death_protection still saved the zombie");

        Zombie totem = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 1));
        totem.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        with(true, () -> totem.hurt(totem.damageSources().generic(), 1000.0F));
        check(totem.isAlive() && totem.hasEffect(MobEffects.FIRE_RESISTANCE), "the plain totem did not save the zombie");

        Zombie off = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        off.setItemInHand(InteractionHand.MAIN_HAND, parse(helper, "stick[death_protection={}]"));
        with(false, () -> off.hurt(off.damageSources().generic(), 1000.0F));
        check(off.isDeadOrDying(), "switch off: a death_protection stick saved the zombie");
        helper.succeed();
    }

    // --- damage_resistant ---

    @GameTest(template = T)
    public static void sys_comp_damage_resistant(GameTestHelper helper) {
        ItemStack stack = parse(helper, "stick[damage_resistant={types:\"#is_fire\"}]");
        ItemEntity item = new ItemEntity(helper.getLevel(), 0, 0, 0, stack);
        check(with(true, () -> item.fireImmune()), "damage_resistant to fire did not make the item entity fire immune");
        check(with(true, () -> !stack.canBeHurtBy(item.damageSources().inFire())), "damage_resistant stack can be hurt by fire");
        check(with(true, () -> stack.canBeHurtBy(item.damageSources().cactus())), "damage_resistant blocks a type it does not list");
        check(with(false, () -> !item.fireImmune() && stack.canBeHurtBy(item.damageSources().inFire())), "switch off: still fire resistant");
        helper.succeed();
    }

    // --- equippable ---

    @GameTest(template = T)
    public static void sys_comp_equippable_use_and_dispense(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            ItemStack stack = parse(helper, "stick[equippable={slot:\"head\"}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            InteractionResultHolder<ItemStack> result = with(true, () -> stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
            check(result.getResult().consumesAction(), "equippable stick was not swapped on use");
            check(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.STICK), "equippable stick is not on the head");
            check(with(true, () -> player.getEquipmentSlotForItem(parse(helper, "stick[equippable={slot:\"legs\"}]"))) == EquipmentSlot.LEGS,
                "getEquipmentSlotForItem ignores equippable");
            check(with(false, () -> player.getEquipmentSlotForItem(parse(helper, "stick[equippable={slot:\"legs\"}]"))) == EquipmentSlot.MAINHAND,
                "switch off: equippable still decides the slot");
        } finally {
            remove(player);
        }
        BlockPos dispenser = new BlockPos(1, 2, 1);
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(2, 2, 1));
        var be = (net.minecraft.world.level.block.entity.DispenserBlockEntity) helper.getBlockEntity(dispenser);
        be.setItem(0, parse(helper, "stick[equippable={slot:\"head\"}]"));
        with(true, () -> {
            helper.getLevel().getBlockState(helper.absolutePos(dispenser)).tick(helper.getLevel(), helper.absolutePos(dispenser), helper.getLevel().random);
            return null;
        });
        check(stand.getItemBySlot(EquipmentSlot.HEAD).is(Items.STICK), "the dispenser did not equip the equippable stick");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_equip_on_interact_and_shear(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            var horse = helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(2, 2, 2));
            ItemStack stack = parse(helper, "stick[equippable={slot:\"body\",equip_on_interact:true,can_be_sheared:true}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var result = with(true, () -> stack.interactLivingEntity(player, horse, InteractionHand.MAIN_HAND));
            check(result.consumesAction() && horse.getItemBySlot(EquipmentSlot.BODY).is(Items.STICK), "equip_on_interact did not equip the horse");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
            var shear = with(true, () -> horse.interact(player, InteractionHand.MAIN_HAND));
            check(shear.consumesAction() && horse.getItemBySlot(EquipmentSlot.BODY).isEmpty(), "shears did not take can_be_sheared equipment off");

            var horse2 = helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(3, 2, 3));
            ItemStack off = parse(helper, "stick[equippable={slot:\"body\",equip_on_interact:true}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, off);
            with(false, () -> off.interactLivingEntity(player, horse2, InteractionHand.MAIN_HAND));
            check(horse2.getItemBySlot(EquipmentSlot.BODY).isEmpty(), "switch off: equip_on_interact equipped the horse");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    // --- glider ---

    @GameTest(template = T)
    public static void sys_comp_glider(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 4, 1.5));
        try {
            player.setOnGround(false);
            player.setItemSlot(EquipmentSlot.CHEST, parse(helper, "stick[glider={},equippable={slot:\"chest\"}]"));
            check(with(true, player::tryToStartFallFlying), "a worn glider did not start gliding");
            player.stopFallFlying();
            check(!with(false, player::tryToStartFallFlying), "switch off: a glider stick glides");
            player.setItemSlot(EquipmentSlot.CHEST, parse(helper, "elytra[!glider]"));
            check(!with(true, player::tryToStartFallFlying), "an elytra without glider still glides");
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            check(with(true, player::tryToStartFallFlying), "the plain elytra stopped gliding");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    // --- weapon, enchantable, tool, repairable ---

    @GameTest(template = T)
    public static void sys_comp_weapon_damage(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        try {
            ItemStack stick = parse(helper, "stick[weapon={item_damage_per_attack:3},max_damage=10,damage=0,max_stack_size=1]");
            player.setItemInHand(InteractionHand.MAIN_HAND, stick);
            check(with(true, () -> stick.hurtEnemy(target, player)), "an item with weapon did not count as used");
            with(true, () -> {
                stick.postHurtEnemy(target, player);
                return null;
            });
            check(stick.getDamageValue() == 3, "weapon item_damage_per_attack 3 gave damage " + stick.getDamageValue());
            ItemStack sword = parse(helper, "iron_sword[weapon={item_damage_per_attack:5}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, sword);
            with(true, () -> {
                sword.postHurtEnemy(target, player);
                return null;
            });
            check(sword.getDamageValue() == 5, "sword with weapon 5 took " + sword.getDamageValue());
            ItemStack offSword = parse(helper, "iron_sword[weapon={item_damage_per_attack:5}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, offSword);
            with(false, () -> {
                offSword.postHurtEnemy(target, player);
                return null;
            });
            check(offSword.getDamageValue() == 1, "switch off: sword took " + offSword.getDamageValue());
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_enchantable_and_trim(GameTestHelper helper) {
        ItemStack stick = parse(helper, "stick[enchantable={value:10}]");
        check(with(true, stick::isEnchantable), "enchantable stick is not enchantable");
        check(with(true, () -> EnchantmentHelper.getEnchantmentCost(helper.getLevel().random, 2, 15, stick)) > 0,
            "enchantable value was not used for the cost");
        check(!with(false, stick::isEnchantable), "switch off: the stick is enchantable");
        ItemStack trim = parse(helper, "stick[provides_trim_material=\"gold\"]");
        check(with(true, () -> TrimMaterials.getFromIngredient(helper.getLevel().registryAccess(), trim))
            .map(h -> h.is(TrimMaterials.GOLD)).orElse(false), "provides_trim_material was not used");
        check(with(false, () -> TrimMaterials.getFromIngredient(helper.getLevel().registryAccess(), trim)).isEmpty(),
            "switch off: the stick provides a trim material");
        helper.succeed();
    }

    // --- potion_duration_scale ---

    @GameTest(template = T)
    public static void sys_comp_potion_duration_scale(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            ItemStack potion = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
            potion.set(NativeComponents.POTION_DURATION_SCALE, 0.5F);
            player.setItemInHand(InteractionHand.MAIN_HAND, potion);
            with(true, () -> potion.finishUsingItem(helper.getLevel(), player));
            MobEffectInstance effect = player.getEffect(MobEffects.MOVEMENT_SPEED);
            check(effect != null && effect.getDuration() == 1800, "scaled potion gave " + (effect == null ? "nothing" : effect.getDuration()));
            player.removeAllEffects();
            ItemStack off = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
            off.set(NativeComponents.POTION_DURATION_SCALE, 0.5F);
            player.setItemInHand(InteractionHand.MAIN_HAND, off);
            with(false, () -> off.finishUsingItem(helper.getLevel(), player));
            MobEffectInstance offEffect = player.getEffect(MobEffects.MOVEMENT_SPEED);
            check(offEffect != null && offEffect.getDuration() == 3600, "switch off: potion was scaled");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    // --- tooltip_display ---

    @GameTest(template = T)
    public static void sys_comp_tooltip_display(GameTestHelper helper) {
        Item.TooltipContext ctx = Item.TooltipContext.of(helper.getLevel());
        ItemStack hidden = parse(helper, "stick[tooltip_display={hide_tooltip:true}]");
        check(with(true, () -> hidden.getTooltipLines(ctx, null, TooltipFlag.NORMAL)).isEmpty(), "hide_tooltip did not hide the tooltip");
        check(!with(false, () -> hidden.getTooltipLines(ctx, null, TooltipFlag.NORMAL)).isEmpty(), "switch off: tooltip hidden");
        ItemStack lore = parse(helper, "stick[lore=['\"vbp lore\"'],tooltip_display={hidden_components:[\"lore\"]}]");
        boolean shown = with(true, () -> lore.getTooltipLines(ctx, null, TooltipFlag.NORMAL)).stream()
            .anyMatch(c -> c.getString().contains("vbp lore"));
        check(!shown, "a hidden lore line was shown");
        boolean shownOff = with(false, () -> lore.getTooltipLines(ctx, null, TooltipFlag.NORMAL)).stream()
            .anyMatch(c -> c.getString().contains("vbp lore"));
        check(shownOff, "switch off: lore hidden");
        helper.succeed();
    }

    // --- entity variants ---

    @GameTest(template = T)
    public static void sys_comp_spawn_egg_variants(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack sheepEgg = parse(helper, "sheep_spawn_egg[sheep/color=\"red\"]");
        Sheep sheep = (Sheep) with(true, () -> EntityType.SHEEP.spawn(level, sheepEgg, null, helper.absolutePos(new BlockPos(1, 2, 1)),
            MobSpawnType.SPAWN_EGG, true, false));
        check(sheep != null && sheep.getColor() == DyeColor.RED, "sheep/color on the spawn egg was not applied");
        ItemStack cowEgg = parse(helper, "cow_spawn_egg[cow/variant=\"warm\"]");
        Cow cow = (Cow) with(true, () -> EntityType.COW.spawn(level, cowEgg, null, helper.absolutePos(new BlockPos(2, 2, 2)),
            MobSpawnType.SPAWN_EGG, true, false));
        @SuppressWarnings("unchecked")
        Optional<Object> data = ((VariantDataHolder<Object>) cow).getVariantData();
        check(data.isPresent() && data.get() == CowVariants.REGISTRIES.get(ResourceLocation.withDefaultNamespace("warm")),
            "cow/variant warm on the spawn egg was not applied");
        Sheep offSheep = (Sheep) with(false, () -> EntityType.SHEEP.spawn(level, parse(helper, "sheep_spawn_egg[sheep/color=\"lime\"]"), null,
            helper.absolutePos(new BlockPos(3, 2, 3)), MobSpawnType.SPAWN_EGG, true, false));
        check(offSheep != null && offSheep.getColor() != DyeColor.LIME, "switch off: sheep/color was applied");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_bucket_writes_variant(GameTestHelper helper) {
        Axolotl axolotl = helper.spawnWithNoFreeWill(EntityType.AXOLOTL, new BlockPos(1, 2, 1));
        axolotl.setVariant(Axolotl.Variant.CYAN);
        ItemStack bucket = new ItemStack(Items.AXOLOTL_BUCKET);
        with(true, () -> {
            axolotl.saveToBucketTag(bucket);
            return null;
        });
        check(bucket.get(com.coolfreeze23.vbparity.systems.component.type.VariantComponents.AXOLOTL_VARIANT) == Axolotl.Variant.CYAN,
            "the axolotl bucket did not get axolotl/variant");
        ItemStack off = new ItemStack(Items.AXOLOTL_BUCKET);
        with(false, () -> {
            axolotl.saveToBucketTag(off);
            return null;
        });
        check(!off.has(com.coolfreeze23.vbparity.systems.component.type.VariantComponents.AXOLOTL_VARIANT), "switch off: bucket got the component");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_blocks_attacks(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            ItemStack stick = parse(helper, "stick[blocks_attacks={block_delay_seconds:0}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, stick);
            with(true, () -> stick.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
            check(player.isUsingItem() && with(true, player::isBlocking), "a blocks_attacks stick does not block");
            check(with(true, () -> stick.getUseAnimation()) == UseAnim.BLOCK, "blocks_attacks animation is not block");
            player.stopUsingItem();
            ItemStack off = parse(helper, "stick[blocks_attacks={block_delay_seconds:0}]");
            player.setItemInHand(InteractionHand.MAIN_HAND, off);
            with(false, () -> off.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
            check(!player.isUsingItem(), "switch off: the stick started blocking");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_sulfur_and_tooltip_text(GameTestHelper helper) {
        Item.TooltipContext ctx = Item.TooltipContext.of(helper.getLevel());
        ItemStack bucket = parse(helper, "stick[sulfur_cube_content={id:\"stone\"}]");
        boolean line = with(true, () -> bucket.getTooltipLines(ctx, null, TooltipFlag.NORMAL)).stream()
            .anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                && tc.getKey().equals("entity.minecraft.sulfur_cube.content"));
        check(line, "sulfur_cube_content has no tooltip line");
        helper.succeed();
    }
}
