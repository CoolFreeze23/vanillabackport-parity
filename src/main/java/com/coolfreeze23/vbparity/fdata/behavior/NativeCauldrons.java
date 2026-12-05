package com.coolfreeze23.vbparity.fdata.behavior;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * FIN-SERVER-10. Native CauldronInteractions: lava and powder snow buckets do nothing (CONSUME) under water, and a water
 * cauldron washes the dye off any item in {@code #cauldron_can_remove_dye} (tag entries are checked before item entries).
 */
public final class NativeCauldrons {
    public static final TagKey<Item> CAULDRON_CAN_REMOVE_DYE = TagKey.create(net.minecraft.core.registries.Registries.ITEM,
        ResourceLocation.withDefaultNamespace("cauldron_can_remove_dye"));

    private NativeCauldrons() {
    }

    /** The native result of using {@code stack} on the cauldron, or null to run the 1.21.1 interaction map. */
    @Nullable
    public static ItemInteractionResult use(CauldronInteraction.InteractionMap interactions, ItemStack stack, BlockState state, Level level, BlockPos pos,
                                            Player player) {
        if (!ParityConfig.on(ParityConfig.NATIVE_CAULDRON_INTERACTIONS)) {
            return null;
        }
        CauldronInteraction mapped = interactions.map().get(stack.getItem());
        if ((mapped == CauldronInteraction.FILL_LAVA && stack.is(Items.LAVA_BUCKET)
            || mapped == CauldronInteraction.FILL_POWDER_SNOW && stack.is(Items.POWDER_SNOW_BUCKET))
            && level.getFluidState(pos.above()).is(FluidTags.WATER)) {
            return ItemInteractionResult.CONSUME;
        }
        if (interactions == CauldronInteraction.WATER) {
            if (stack.is(CAULDRON_CAN_REMOVE_DYE)) {
                return washDye(stack, state, level, pos, player);
            }
            if (mapped == CauldronInteraction.DYED_ITEM) {
                // Native has no per-item dye entries: an item taken out of the tag is not washed.
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        }
        return null;
    }

    /** Native dyedItemIteration (no #dyeable test). */
    private static ItemInteractionResult washDye(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (!stack.has(DataComponents.DYED_COLOR)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            stack.remove(DataComponents.DYED_COLOR);
            player.awardStat(Stats.CLEAN_ARMOR);
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
