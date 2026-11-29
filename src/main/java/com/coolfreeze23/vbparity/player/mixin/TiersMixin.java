package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PlayerTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-TW15: tool repair ingredients are the current game's {@code #<material>_tool_materials} tags (same vanilla items),
 * so datapacks can add repair materials.
 */
@Mixin(Tiers.class)
public abstract class TiersMixin {
    @Inject(method = "getRepairIngredient", at = @At("HEAD"), cancellable = true)
    private void vbp$tagRepair(CallbackInfoReturnable<Ingredient> cir) {
        TagKey<Item> tag = switch ((Tiers) (Object) this) {
            case WOOD -> PlayerTags.WOODEN_TOOL_MATERIALS;
            case STONE -> PlayerTags.STONE_TOOL_MATERIALS;
            case IRON -> PlayerTags.IRON_TOOL_MATERIALS;
            case DIAMOND -> PlayerTags.DIAMOND_TOOL_MATERIALS;
            case GOLD -> PlayerTags.GOLD_TOOL_MATERIALS;
            case NETHERITE -> PlayerTags.NETHERITE_TOOL_MATERIALS;
        };
        cir.setReturnValue(Ingredient.of(tag));
    }
}
