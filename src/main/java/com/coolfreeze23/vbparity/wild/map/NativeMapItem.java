package com.coolfreeze23.vbparity.wild.map;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.MapPostProcessing;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * A plain MapItem, as natively. Only the tooltip differs from 1.21.1's MapItem: it is native 26.3 MapId#addToTooltip
 * ("#id" unless renamed or being post-processed, "Locked", scale and level in advanced tooltips, "Unknown Map" when the
 * data is missing). 1.21.1 adds its "#id" line from ItemStack for filled_map only.
 */
public class NativeMapItem extends MapItem {
    private static final Component LOCKED_TEXT = Component.translatable("filled_map.locked").withStyle(ChatFormatting.GRAY);

    public NativeMapItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        MapId id = stack.get(DataComponents.MAP_ID);
        if (id == null) {
            return;
        }
        MapItemSavedData data = context.mapData(id);
        if (data == null) {
            lines.add(Component.translatable("filled_map.unknown").withStyle(ChatFormatting.GRAY));
            return;
        }
        MapPostProcessing postProcessing = stack.get(DataComponents.MAP_POST_PROCESSING);
        if (stack.get(DataComponents.CUSTOM_NAME) == null && postProcessing == null) {
            lines.add(Component.translatable("filled_map.id", id.id()).withStyle(ChatFormatting.GRAY));
        }
        if (data.locked || postProcessing == MapPostProcessing.LOCK) {
            lines.add(LOCKED_TEXT);
        }
        if (flag.isAdvanced()) {
            int scaleToAdd = postProcessing == MapPostProcessing.SCALE ? 1 : 0;
            int scale = Math.min(data.scale + scaleToAdd, 4);
            lines.add(Component.translatable("filled_map.scale", 1 << scale).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("filled_map.level", scale, 4).withStyle(ChatFormatting.GRAY));
        }
    }
}
