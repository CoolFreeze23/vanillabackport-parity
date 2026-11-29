package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.component.type.NativeUseAnimation;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.ArmorDyeRecipe;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** SYS-31 follow-up: native default components on vanilla items, native entity predicates, dye recipes, cloud scaling. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SysComponentDefaultsGameTests {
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

    @GameTest(template = T)
    public static void sys_comp_native_defaults_present(GameTestHelper helper) {
        check(new ItemStack(Items.BREAD).has(NativeComponents.CONSUMABLE), "bread has no default consumable");
        check(new ItemStack(Items.POTION).get(NativeComponents.CONSUMABLE).animation() == NativeUseAnimation.DRINK, "potion is not a drink");
        check(new ItemStack(Items.POTION).get(NativeComponents.USE_REMAINDER).convertInto().is(Items.GLASS_BOTTLE), "potion has no bottle remainder");
        check(new ItemStack(Items.DRIED_KELP).get(NativeComponents.CONSUMABLE).consumeSeconds() == 0.8F, "dried kelp is not 0.8 s");
        check(new ItemStack(Items.ENDER_PEARL).get(NativeComponents.USE_COOLDOWN).seconds() == 1.0F, "ender pearl has no 1 s cooldown");
        check(new ItemStack(Items.DIAMOND_SWORD).get(NativeComponents.WEAPON).itemDamagePerAttack() == 1, "sword weapon is not 1");
        check(new ItemStack(Items.IRON_AXE).get(NativeComponents.WEAPON).disableBlockingForSeconds() == 5.0F, "axe does not disable shields 5 s");
        check(new ItemStack(Items.DIAMOND_SWORD).get(NativeComponents.ENCHANTABLE).value() == 10, "diamond sword enchantable is not 10");
        check(new ItemStack(Items.DIAMOND_SWORD).get(NativeComponents.REPAIRABLE).isValidRepairItem(new ItemStack(Items.DIAMOND)),
            "diamond sword is not repaired by diamonds");
        check(!ComponentExtras.canDestroyBlocksInCreative(new ItemStack(Items.DIAMOND_SWORD)), "sword tool can destroy blocks in creative");
        check(new ItemStack(Items.IRON_CHESTPLATE).get(NativeComponents.EQUIPPABLE).equipmentSlot() == EquipmentSlot.CHEST, "chestplate slot");
        check(new ItemStack(Items.CARVED_PUMPKIN).get(NativeComponents.EQUIPPABLE).cameraOverlay().isPresent(), "pumpkin has no overlay");
        check(new ItemStack(Items.ELYTRA).has(NativeComponents.GLIDER) && new ItemStack(Items.ELYTRA).has(NativeComponents.EQUIPPABLE), "elytra");
        check(new ItemStack(Items.SHIELD).has(NativeComponents.BLOCKS_ATTACKS), "shield has no blocks_attacks");
        check(new ItemStack(Items.TOTEM_OF_UNDYING).has(NativeComponents.DEATH_PROTECTION), "totem has no death_protection");
        check(new ItemStack(Items.NETHERITE_SWORD).get(NativeComponents.DAMAGE_RESISTANT).isResistantTo(helper.getLevel().damageSources().inFire()),
            "netherite is not damage_resistant to fire");
        check(new ItemStack(Items.STICK).has(NativeComponents.BREAK_SOUND) && new ItemStack(Items.STICK).has(NativeComponents.TOOLTIP_DISPLAY),
            "common item components missing");
        check(new ItemStack(Items.RED_DYE).get(NativeComponents.DYE) == DyeColor.RED, "red dye has no dye component");
        check(new ItemStack(Items.LINGERING_POTION).get(NativeComponents.POTION_DURATION_SCALE) == 0.25F, "lingering potion scale");
        check(new ItemStack(Items.WHITE_CARPET).get(NativeComponents.EQUIPPABLE).canBeSheared(), "carpet llama swag");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_default_eating_happens_once(GameTestHelper helper) {
        ServerPlayer player = SysComponentGameTests.survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            for (boolean on : new boolean[]{true, false}) {
                player.getFoodData().setFoodLevel(5);
                player.getFoodData().setSaturation(0.0F);
                player.removeAllEffects();
                ItemStack apple = new ItemStack(Items.GOLDEN_APPLE, 2);
                player.setItemInHand(InteractionHand.MAIN_HAND, apple);
                with(on, () -> apple.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
                with(on, () -> apple.finishUsingItem(helper.getLevel(), player));
                check(player.getFoodData().getFoodLevel() == 9, "switch " + on + ": golden apple fed " + (player.getFoodData().getFoodLevel() - 5));
                check(apple.getCount() == 1, "switch " + on + ": golden apple count " + apple.getCount());
                MobEffectInstance absorption = player.getEffect(MobEffects.ABSORPTION);
                check(absorption != null && absorption.getDuration() == 2400, "switch " + on + ": golden apple effects");
            }
            ItemStack stew = new ItemStack(Items.MUSHROOM_STEW);
            player.setItemInHand(InteractionHand.MAIN_HAND, stew);
            ItemStack bowl = with(true, () -> stew.finishUsingItem(helper.getLevel(), player));
            check(bowl.is(Items.BOWL) && bowl.getCount() == 1, "stew did not leave exactly one bowl");
            check(player.getInventory().countItem(Items.BOWL) == 0, "stew left an extra bowl in the inventory");
        } finally {
            SysComponentGameTests.remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_default_armor_and_shield(GameTestHelper helper) {
        ServerPlayer player = SysComponentGameTests.survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            ItemStack helmet = new ItemStack(Items.IRON_HELMET);
            player.setItemInHand(InteractionHand.MAIN_HAND, helmet);
            with(true, () -> helmet.use(helper.getLevel(), player, InteractionHand.MAIN_HAND));
            check(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "armor was not equipped through equippable");
            check(player.getMainHandItem().isEmpty(), "armor was kept in hand");
            ItemStack shield = new ItemStack(Items.SHIELD);
            player.setItemInHand(InteractionHand.OFF_HAND, shield);
            with(true, () -> shield.use(helper.getLevel(), player, InteractionHand.OFF_HAND));
            check(player.isUsingItem() && with(true, shield::getUseAnimation) == UseAnim.BLOCK, "shield does not block via blocks_attacks");
            check(!with(true, player::isBlocking), "shield blocks before its 0.25 s delay");
        } finally {
            SysComponentGameTests.remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_native_entity_predicate(GameTestHelper helper) {
        String json = "{\"minecraft:components\":{\"minecraft:sheep/color\":\"white\"},\"minecraft:type_specific/sheep\":{\"sheared\":false},"
            + "\"minecraft:entity_type\":\"minecraft:sheep\",\"minecraft:entity_tags\":{\"none_of\":[\"vbp_skip\"]}}";
        RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        EntityPredicate predicate = EntityPredicate.CODEC.parse(ops, JsonParser.parseString(json))
            .getOrThrow(e -> new GameTestAssertException("native entity predicate did not parse: " + e));
        Sheep white = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(1, 2, 1));
        white.setColor(DyeColor.WHITE);
        Sheep red = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(2, 2, 2));
        red.setColor(DyeColor.RED);
        Sheep sheared = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, 2, 3));
        sheared.setColor(DyeColor.WHITE);
        sheared.setSheared(true);
        Sheep tagged = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(1, 2, 3));
        tagged.setColor(DyeColor.WHITE);
        tagged.addTag("vbp_skip");
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 1));
        ServerLevel level = helper.getLevel();
        check(with(true, () -> predicate.matches(level, white.position(), white)), "white sheep does not match");
        check(!with(true, () -> predicate.matches(level, red.position(), red)), "red sheep matches sheep/color white");
        check(!with(true, () -> predicate.matches(level, sheared.position(), sheared)), "sheared sheep matches sheared:false");
        check(!with(true, () -> predicate.matches(level, tagged.position(), tagged)), "entity_tags none_of was ignored");
        check(!with(true, () -> predicate.matches(level, cow.position(), cow)), "cow matches entity_type sheep");
        check(with(false, () -> predicate.matches(level, red.position(), red)), "switch off: components still checked");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_dye_component_recipes(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(Items.LEATHER_HELMET);
        ItemStack dye = SysComponentGameTests.parse(helper, "red_dye[dye=\"blue\"]");
        CraftingInput input = CraftingInput.of(2, 1, List.of(helmet, dye));
        ArmorDyeRecipe recipe = new ArmorDyeRecipe(CraftingBookCategory.MISC);
        int blue = DyedItemColor.applyDyes(new ItemStack(Items.LEATHER_HELMET), List.of((DyeItem) Items.BLUE_DYE)).get(DataComponents.DYED_COLOR).rgb();
        ItemStack dyed = with(true, () -> recipe.assemble(input, helper.getLevel().registryAccess()));
        check(dyed.get(DataComponents.DYED_COLOR).rgb() == blue, "the armor dye recipe ignored the dye component");
        ItemStack off = with(false, () -> recipe.assemble(input, helper.getLevel().registryAccess()));
        check(off.get(DataComponents.DYED_COLOR).rgb() != blue, "switch off: the dye component was used");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_cloud_scales_custom_effects(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        AreaEffectCloud cloud = new AreaEffectCloud(helper.getLevel(), zombie.getX(), zombie.getY(), zombie.getZ());
        cloud.setPotionContents(new PotionContents(Optional.empty(), Optional.empty(), List.of(new MobEffectInstance(MobEffects.GLOWING, 400, 0))));
        cloud.setWaitTime(0);
        cloud.setRadius(3.0F);
        ((com.coolfreeze23.vbparity.player.PotionScale.CloudScale) cloud).vbp$setPotionDurationScale(0.25F);
        helper.getLevel().addFreshEntity(cloud);
        with(true, () -> {
            for (int i = 0; i < 6; i++) {
                cloud.tick();
            }
            return null;
        });
        MobEffectInstance glowing = zombie.getEffect(MobEffects.GLOWING);
        check(glowing != null && glowing.getDuration() <= 100, "cloud custom effect was not scaled ("
            + (glowing == null ? "none" : glowing.getDuration()) + ")");
        cloud.discard();
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_food_split(GameTestHelper helper) {
        var food = new ItemStack(Items.GOLDEN_APPLE).get(DataComponents.FOOD);
        check(food.eatSeconds() == 1.6F && food.effects().isEmpty() && food.usingConvertsTo().isEmpty(),
            "default golden apple food still carries 1.21.1 fields");
        var kelpFood = new ItemStack(Items.DRIED_KELP).get(DataComponents.FOOD);
        check(kelpFood.eatSeconds() == 1.6F, "default kelp food still carries its eat time");
        var player = SysComponentGameTests.survivalPlayer(helper, new Vec3(1.5, 2, 1.5));
        try {
            check(with(true, () -> new ItemStack(Items.DRIED_KELP).getUseDuration(player)) == 16, "switch on: kelp is not 0.8 s");
            check(with(false, () -> new ItemStack(Items.DRIED_KELP).getUseDuration(player)) == 16, "switch off: kelp lost its 1.21.1 eat time");
        } finally {
            SysComponentGameTests.remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_delayed_defaults(GameTestHelper helper) {
        var gold = new ItemStack(Items.GOLD_INGOT);
        var trim = gold.get(NativeComponents.PROVIDES_TRIM_MATERIAL);
        check(trim != null && trim.is(net.minecraft.world.item.armortrim.TrimMaterials.GOLD) && trim.isBound(), "gold has no lazy trim material");
        check(with(true, () -> net.minecraft.world.item.armortrim.TrimMaterials.getFromIngredient(helper.getLevel().registryAccess(), gold))
            .map(h -> h.is(net.minecraft.world.item.armortrim.TrimMaterials.GOLD)).orElse(false), "gold trim not resolved for smithing");
        var pattern = new ItemStack(Items.FLOWER_BANNER_PATTERN).get(NativeComponents.PROVIDES_BANNER_PATTERNS);
        check(pattern != null && pattern.patterns().size() > 0
            && pattern.patterns().stream().anyMatch(h -> h.is(net.minecraft.world.level.block.entity.BannerPatterns.FLOWER)),
            "flower banner pattern has no lazy pattern set");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_comp_entity_partial_predicates(GameTestHelper helper) {
        RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        EntityPredicate plains = EntityPredicate.CODEC.parse(ops, JsonParser.parseString(
                "{\"minecraft:predicates\":{\"minecraft:villager/variant\":\"minecraft:plains\"}}"))
            .getOrThrow(e -> new GameTestAssertException("villager/variant predicate did not parse: " + e));
        EntityPredicate damage = EntityPredicate.CODEC.parse(ops, JsonParser.parseString(
                "{\"minecraft:predicates\":{\"minecraft:damage\":{\"durability\":{\"min\":1}}}}"))
            .getOrThrow(e -> new GameTestAssertException("damage predicate did not parse: " + e));
        var a = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        a.setVillagerData(a.getVillagerData().setType(net.minecraft.world.entity.npc.VillagerType.PLAINS));
        var b = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(3, 2, 3));
        b.setVillagerData(b.getVillagerData().setType(net.minecraft.world.entity.npc.VillagerType.DESERT));
        ServerLevel level = helper.getLevel();
        check(with(true, () -> plains.matches(level, a.position(), a)), "plains villager does not match villager/variant plains");
        check(!with(true, () -> plains.matches(level, b.position(), b)), "desert villager matches villager/variant plains");
        check(!with(true, () -> damage.matches(level, a.position(), a)), "an item-only predicate matched an entity");
        check(with(false, () -> plains.matches(level, b.position(), b)), "switch off: partial predicates still checked");
        helper.succeed();
    }
}
