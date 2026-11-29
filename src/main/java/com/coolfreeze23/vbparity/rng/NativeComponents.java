package com.coolfreeze23.vbparity.rng;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/**
 * native_item_components: item components the current game changed for every item of a kind.
 * Swords (every vanilla sword and VB's copper sword, the ones whose id is in the minecraft namespace): native
 * ToolMaterial.applySwordProperties, i.e. cobweb 15 (mines and drops), {@code #sword_instantly_mines} (bamboo, bamboo
 * sapling) at Float.MAX_VALUE, {@code #sword_efficient} 1.5, default speed 1, 2 damage per block. 1.21.1 has no
 * sword_instantly_mines rule (bamboo was instamined through NeoForge's SWORD_DIG ability instead).
 * Animal armour enchantability: see ArmorEnchantabilityMixin.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class NativeComponents {
    public static final TagKey<Block> SWORD_INSTANTLY_MINES = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("sword_instantly_mines"));

    private NativeComponents() {
    }

    public static Tool nativeSwordTool() {
        return new Tool(List.of(
            Tool.Rule.minesAndDrops(List.of(Blocks.COBWEB), 15.0F),
            Tool.Rule.overrideSpeed(SWORD_INSTANTLY_MINES, Float.MAX_VALUE),
            Tool.Rule.overrideSpeed(BlockTags.SWORD_EFFICIENT, 1.5F)
        ), 1.0F, 2);
    }

    @SubscribeEvent
    public static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        if (!ParityConfig.on(ParityConfig.NATIVE_ITEM_COMPONENTS)) {
            return;
        }
        event.modifyMatching(
            item -> item instanceof SwordItem && "minecraft".equals(BuiltInRegistries.ITEM.getKey(item).getNamespace()),
            builder -> builder.set(DataComponents.TOOL, nativeSwordTool()));
    }
}
