package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PlayerTags;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The current game's ShearsItem.
 * <ul>
 *   <li>VP-TW15: the leaves, wool and vine/glow lichen speed rules read {@code #shears_extreme_breaking_speed},
 *   {@code #shears_major_breaking_speed} and {@code #shears_minor_breaking_speed} (same vanilla members); VB's appended
 *   wool stair and slab rules are kept.</li>
 *   <li>VP-TW14 (native_shears_stat): every block broken with shears counts toward "times used".</li>
 * </ul>
 */
@Mixin(ShearsItem.class)
public abstract class ShearsItemMixin {
    @ModifyReturnValue(method = "createToolProperties", at = @At("RETURN"))
    private static Tool vbp$tagRules(Tool original) {
        List<Tool.Rule> rules = new ArrayList<>();
        for (Tool.Rule rule : original.rules()) {
            if (rule.blocks().unwrapKey().filter(k -> k.equals(BlockTags.LEAVES)).isPresent()) {
                rules.add(Tool.Rule.overrideSpeed(PlayerTags.SHEARS_EXTREME, rule.speed().orElse(15.0F)));
            } else if (rule.blocks().unwrapKey().filter(k -> k.equals(BlockTags.WOOL)).isPresent()) {
                rules.add(Tool.Rule.overrideSpeed(PlayerTags.SHEARS_MAJOR, rule.speed().orElse(5.0F)));
            } else if (rule.blocks().unwrapKey().isEmpty() && rule.blocks().size() == 2
                && rule.blocks().stream().allMatch(h -> h.value() == Blocks.VINE || h.value() == Blocks.GLOW_LICHEN)) {
                rules.add(Tool.Rule.overrideSpeed(PlayerTags.SHEARS_MINOR, rule.speed().orElse(2.0F)));
            } else {
                rules.add(rule);
            }
        }
        return new Tool(rules, original.defaultMiningSpeed(), original.damagePerBlock());
    }

    @ModifyReturnValue(method = "mineBlock", at = @At("RETURN"))
    private boolean vbp$alwaysUsed(boolean used, ItemStack stack) {
        return used || ParityConfig.NATIVE_SHEARS_STAT.get() && stack.has(DataComponents.TOOL);
    }
}
