package com.coolfreeze23.vbparity.systems.component;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import org.jetbrains.annotations.Nullable;

/**
 * Fields the current game added to 1.21.1 component records: {@code tool.can_destroy_blocks_in_creative} and
 * {@code attribute_modifiers[].display}. The records cannot grow, so the values are kept per decoded instance (component
 * values are immutable and shared by every copy of a stack) and written back by the wrapped codecs.
 */
public final class ComponentExtras {
    private static final Map<Tool, Boolean> TOOL_NO_CREATIVE = new MapMaker().weakKeys().makeMap();
    private static final Map<AttributeModifier, AttributeDisplay> DISPLAY = new MapMaker().weakKeys().makeMap();

    private ComponentExtras() {
    }

    /** Records a decoded tool's flag on this instance. */
    public static Tool withCanDestroyInCreative(Tool tool, boolean canDestroy) {
        TOOL_NO_CREATIVE.put(tool, !canDestroy);
        return tool;
    }

    public static boolean canDestroyBlocksInCreative(Tool tool) {
        Boolean noCreative = TOOL_NO_CREATIVE.get(tool);
        return noCreative == null || !noCreative;
    }

    /**
     * The flag of the stack's tool. A tool that came from a save, a command or a datapack carries its own flag; the
     * default tool of swords, tridents and maces has {@code can_destroy_blocks_in_creative:false} natively.
     */
    public static boolean canDestroyBlocksInCreative(ItemStack stack) {
        Tool tool = stack.get(net.minecraft.core.component.DataComponents.TOOL);
        if (tool == null) {
            return true;
        }
        Boolean noCreative = TOOL_NO_CREATIVE.get(tool);
        if (noCreative != null) {
            return !noCreative;
        }
        var item = stack.getItem();
        return !(item instanceof net.minecraft.world.item.SwordItem || item instanceof net.minecraft.world.item.TridentItem
            || item instanceof net.minecraft.world.item.MaceItem);
    }

    /** Native {@code Item.canDestroyBlock}'s tool rule: a tool that may not destroy blocks in creative stops creative players. */
    public static boolean toolAllowsDestroy(ItemStack stack, Player player) {
        if (!NativeComponents.on()) {
            return true;
        }
        return canDestroyBlocksInCreative(stack) || !player.getAbilities().instabuild;
    }

    public static AttributeModifier withDisplay(AttributeModifier modifier, AttributeDisplay display) {
        if (display.type() != AttributeDisplay.Type.DEFAULT) {
            DISPLAY.put(modifier, display);
        }
        return modifier;
    }

    public static AttributeDisplay display(AttributeModifier modifier) {
        AttributeDisplay display = DISPLAY.get(modifier);
        return display != null ? display : AttributeDisplay.DEFAULT;
    }

    @Nullable
    public static AttributeDisplay displayOrNull(AttributeModifier modifier) {
        return DISPLAY.get(modifier);
    }
}
