package com.coolfreeze23.vbparity.vblocks;

import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jetbrains.annotations.Nullable;

/**
 * VBLK-D01: native Block.dropFromBlockInteractLootTable and the four block_interact loot tables
 * (harvest/sweet_berry_bush, harvest/cave_vine, harvest/beehive, carve/pumpkin), drawn from the tables' per-world
 * random sequences. 1.21.1 has no block_interact parameter set; {@link #PARAM_SET} is registered as
 * minecraft:block_interact unless another mod already did (required block_state; optional block_entity, tool).
 * Native's interacting_entity parameter has no 1.21.1 equivalent, so it is not passed.
 */
public final class BlockInteractLoot {
    public static final ResourceLocation PARAM_SET_ID = ResourceLocation.withDefaultNamespace("block_interact");
    public static final LootContextParamSet PARAM_SET = new LootContextParamSet.Builder()
        .required(LootContextParams.BLOCK_STATE)
        .optional(LootContextParams.BLOCK_ENTITY)
        .optional(LootContextParams.TOOL)
        .build();
    public static final ResourceKey<LootTable> HARVEST_SWEET_BERRY_BUSH = key("harvest/sweet_berry_bush");
    public static final ResourceKey<LootTable> HARVEST_CAVE_VINE = key("harvest/cave_vine");
    public static final ResourceKey<LootTable> HARVEST_BEEHIVE = key("harvest/beehive");
    public static final ResourceKey<LootTable> CARVE_PUMPKIN = key("carve/pumpkin");

    @Nullable
    public static LootContextParamSet registered;

    /** The tool of the hive harvest in progress (BeehiveBlock.useItemOn), or null (dispensers, direct calls). */
    public static final ThreadLocal<ItemStack> HIVE_TOOL = new ThreadLocal<>();

    private BlockInteractLoot() {
    }

    private static ResourceKey<LootTable> key(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(path));
    }

    /** Native Block.dropFromBlockInteractLootTable. */
    public static boolean drop(ServerLevel level, ResourceKey<LootTable> key, BlockState state, @Nullable BlockEntity blockEntity,
                               @Nullable ItemStack tool, BiConsumer<ServerLevel, ItemStack> consumer) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.BLOCK_STATE, state)
            .withOptionalParameter(LootContextParams.BLOCK_ENTITY, blockEntity)
            .withOptionalParameter(LootContextParams.TOOL, tool)
            .create(registered != null ? registered : PARAM_SET);
        List<ItemStack> drops = table.getRandomItems(params);
        if (drops.isEmpty()) {
            return false;
        }
        drops.forEach(stack -> consumer.accept(level, stack));
        return true;
    }

    /** Native CaveVines.use. */
    public static InteractionResult caveVinesUse(@Nullable Entity entity, BlockState state, Level level, BlockPos pos) {
        if (!state.getValue(CaveVines.BERRIES)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            drop(server, HARVEST_CAVE_VINE, state, level.getBlockEntity(pos), null, (l, stack) -> Block.popResource(l, pos, stack));
            float pitch = Mth.randomBetween(server.getRandom(), 0.8F, 1.2F);
            server.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, pitch);
            BlockState picked = state.setValue(CaveVines.BERRIES, false);
            server.setBlock(pos, picked, 2);
            server.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, picked));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
