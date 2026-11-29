package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The current game's BlockItem.
 * <ul>
 *   <li>VP-UI13 (native_placement_context): scaffolding and powder snow use the placement collision context (an empty
 *   shape), so mobs, items or players in the spot never block them.</li>
 *   <li>VP-UI19 (native_player_fixes): block-entity data whose "id" names another block entity type is ignored.</li>
 * </ul>
 */
@Mixin(BlockItem.class)
public abstract class BlockItemPlayerMixin {
    @WrapOperation(method = "canPlace", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isUnobstructed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Z"))
    private boolean vbp$placementContext(Level level, BlockState state, BlockPos pos, CollisionContext context, Operation<Boolean> original) {
        if ((state.is(Blocks.SCAFFOLDING) || state.is(Blocks.POWDER_SNOW)) && ParityConfig.NATIVE_PLACEMENT_CONTEXT.get()) {
            return true;
        }
        return original.call(level, state, pos, context);
    }

    @WrapOperation(method = "updateCustomBlockEntityTag(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/CustomData;loadInto(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/HolderLookup$Provider;)Z"))
    private static boolean vbp$matchingType(CustomData data, BlockEntity blockEntity, HolderLookup.Provider registries, Operation<Boolean> original) {
        if (ParityConfig.NATIVE_PLAYER_FIXES.get()) {
            String id = data.copyTag().getString("id");
            ResourceLocation parsed = id.isEmpty() ? null : ResourceLocation.tryParse(id);
            ResourceLocation actual = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
            if (parsed == null || !parsed.equals(actual)) {
                return false;
            }
        }
        return original.call(data, blockEntity, registries);
    }
}
