package com.coolfreeze23.vbparity.etrade.golden;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * AI-SLF-D3 / AI-VAR-D2: the native golden dandelion ({@code Blocks.GOLDEN_DANDELION}, {@code POTTED_GOLDEN_DANDELION},
 * its block item), the {@code item.golden_dandelion.use/unuse} sounds and the {@code pause/reset_mob_growth} particles.
 * Each vanilla id is registered only when no other mod did; the code then works with whichever object holds the id.
 * The objects always exist (so saves keep them); the {@code golden_dandelion} switch gates the age lock, the recipes,
 * the trade and the creative tab entry.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class GoldenDandelion {
    public static final ResourceLocation ID = ResourceLocation.withDefaultNamespace("golden_dandelion");
    public static final ResourceLocation POTTED_ID = ResourceLocation.withDefaultNamespace("potted_golden_dandelion");
    public static final ResourceLocation USE_ID = ResourceLocation.withDefaultNamespace("item.golden_dandelion.use");
    public static final ResourceLocation UNUSE_ID = ResourceLocation.withDefaultNamespace("item.golden_dandelion.unuse");
    public static final ResourceLocation PAUSE_ID = ResourceLocation.withDefaultNamespace("pause_mob_growth");
    public static final ResourceLocation RESET_ID = ResourceLocation.withDefaultNamespace("reset_mob_growth");
    public static final TagKey<EntityType<?>> CANNOT_BE_AGE_LOCKED =
        TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace("cannot_be_age_locked"));

    private static boolean ownPot;
    /** Our particle types (null when another mod owns the id; its own client code then renders it). */
    public static SimpleParticleType ownPause;
    public static SimpleParticleType ownReset;
    private static Item item = Items.AIR;

    private GoldenDandelion() {
    }

    public static boolean on() {
        return ParityConfig.GOLDEN_DANDELION.get();
    }

    public static Item item() {
        if (item == Items.AIR) {
            item = BuiltInRegistries.ITEM.get(ID);
        }
        return item;
    }

    public static boolean is(ItemStack stack) {
        Item i = item();
        return i != Items.AIR && stack.is(i);
    }

    public static Block block() {
        return BuiltInRegistries.BLOCK.get(ID);
    }

    public static boolean is(net.minecraft.world.level.block.state.BlockState state) {
        Block b = block();
        return b != Blocks.AIR && state.is(b);
    }

    public static SoundEvent sound(boolean use) {
        return BuiltInRegistries.SOUND_EVENT.get(use ? USE_ID : UNUSE_ID);
    }

    public static ParticleOptions particle(boolean pause) {
        ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.get(pause ? PAUSE_ID : RESET_ID);
        return type instanceof ParticleOptions options ? options : null;
    }

    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            if (!BuiltInRegistries.BLOCK.containsKey(ID)) {
                helper.register(ID, new FlowerBlock(MobEffects.SATURATION, 0.35F, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY)));
            }
            if (!BuiltInRegistries.BLOCK.containsKey(POTTED_ID)) {
                Block flower = BuiltInRegistries.BLOCK.get(ID);
                helper.register(POTTED_ID, new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, () -> flower,
                    BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY)));
                ownPot = true;
            }
        });
        event.register(Registries.ITEM, helper -> {
            if (!BuiltInRegistries.ITEM.containsKey(ID)) {
                helper.register(ID, new BlockItem(BuiltInRegistries.BLOCK.get(ID), new Item.Properties()));
            }
        });
        event.register(Registries.SOUND_EVENT, helper -> {
            for (ResourceLocation id : new ResourceLocation[] {USE_ID, UNUSE_ID}) {
                if (!BuiltInRegistries.SOUND_EVENT.containsKey(id)) {
                    helper.register(id, SoundEvent.createVariableRangeEvent(id));
                }
            }
        });
        event.register(Registries.PARTICLE_TYPE, helper -> {
            if (!BuiltInRegistries.PARTICLE_TYPE.containsKey(PAUSE_ID)) {
                ownPause = new SimpleParticleType(false);
                helper.register(PAUSE_ID, ownPause);
            }
            if (!BuiltInRegistries.PARTICLE_TYPE.containsKey(RESET_ID)) {
                ownReset = new SimpleParticleType(false);
                helper.register(RESET_ID, ownReset);
            }
        });
    }

    /** Native FireBlock.bootStrap {@code setFlammable(GOLDEN_DANDELION, 60, 100)}; the potted plant joins the empty pot. */
    public static void commonSetup() {
        ((FireBlock) Blocks.FIRE).setFlammable(block(), 60, 100);
        if (ownPot) {
            ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(ID, () -> BuiltInRegistries.BLOCK.get(POTTED_ID));
        }
    }

    /** Native creative tab: food and drinks, after the beetroot. */
    @SubscribeEvent
    static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS && on() && item() != Items.AIR) {
            event.insertAfter(new ItemStack(Items.BEETROOT), new ItemStack(item()), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }
}
