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
        // if/else instead of an enum switch: javac would emit a synthetic $1 switch-map class, which Mixin 0.15 cannot load
        Tiers tier = (Tiers) (Object) this;
        TagKey<Item> tag;
        if (tier == Tiers.WOOD) {
            tag = PlayerTags.WOODEN_TOOL_MATERIALS;
        } else if (tier == Tiers.STONE) {
            tag = PlayerTags.STONE_TOOL_MATERIALS;
        } else if (tier == Tiers.IRON) {
            tag = PlayerTags.IRON_TOOL_MATERIALS;
        } else if (tier == Tiers.DIAMOND) {
            tag = PlayerTags.DIAMOND_TOOL_MATERIALS;
        } else if (tier == Tiers.GOLD) {
            tag = PlayerTags.GOLD_TOOL_MATERIALS;
        } else if (tier == Tiers.NETHERITE) {
            tag = PlayerTags.NETHERITE_TOOL_MATERIALS;
        } else {
            return;
        }
        cir.setReturnValue(Ingredient.of(tag));
    }
}
