package com.coolfreeze23.vbparity.devcheck;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * Block-entity renderer scene (VBP_SCENE=ber): open double chests (vanilla + copper), beacon beam, decorated pots
 * mid-wobble, bell, banners, skulls, shulker box, conduit, enchanting table, lectern, spawner, copper golem statue.
 */
public class SceneBer implements DevScene {
    private BlockPos origin;
    private BlockPos potA;
    private BlockPos potB;

    @Override
    public void stage(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000);
        origin = player.blockPosition();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -6; dz <= 16; dz++) {
                level.setBlock(origin.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 2);
                for (int dy = 0; dy < 10; dy++) {
                    level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        // Row 1 (z+4): double chest, double copper chest, both open; shulker box open.
        doubleChest(level, origin.offset(-8, 0, 4), Blocks.CHEST.defaultBlockState());
        Block copperChest = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace("copper_chest"));
        if (copperChest != Blocks.AIR) {
            doubleChest(level, origin.offset(-5, 0, 4), copperChest.defaultBlockState());
        }
        BlockPos shulker = origin.offset(-2, 0, 4);
        level.setBlock(shulker, Blocks.RED_SHULKER_BOX.defaultBlockState(), 3);
        level.blockEvent(shulker, Blocks.RED_SHULKER_BOX, 1, 1);
        potA = origin.offset(0, 0, 4);
        potB = origin.offset(2, 0, 4);
        level.setBlock(potA, Blocks.DECORATED_POT.defaultBlockState(), 3);
        level.setBlock(potB, Blocks.DECORATED_POT.defaultBlockState(), 3);
        level.setBlock(origin.offset(4, 0, 4), Blocks.BELL.defaultBlockState(), 3);
        level.setBlock(origin.offset(6, 0, 4), Blocks.RED_BANNER.defaultBlockState(), 3);
        level.setBlock(origin.offset(8, 0, 4), Blocks.CONDUIT.defaultBlockState(), 3);
        // Row 2 (z+7): skulls, enchanting table, lectern with book, spawner, statue.
        String[] heads = {"skeleton_skull", "wither_skeleton_skull", "zombie_head", "creeper_head", "piglin_head", "dragon_head", "player_head"};
        for (int i = 0; i < heads.length; i++) {
            level.setBlock(origin.offset(-9 + i * 2, 0, 7), BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(heads[i])).defaultBlockState(), 3);
        }
        level.setBlock(origin.offset(5, 0, 7), Blocks.ENCHANTING_TABLE.defaultBlockState(), 3);
        BlockPos lectern = origin.offset(7, 0, 7);
        level.setBlock(lectern, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.NORTH), 3);
        if (level.getBlockEntity(lectern) instanceof LecternBlockEntity be) {
            be.setBook(new ItemStack(Items.WRITABLE_BOOK));
            level.setBlock(lectern, level.getBlockState(lectern).setValue(LecternBlock.HAS_BOOK, true), 3);
        }
        BlockPos spawner = origin.offset(9, 0, 7);
        level.setBlock(spawner, Blocks.SPAWNER.defaultBlockState(), 3);
        if (level.getBlockEntity(spawner) instanceof SpawnerBlockEntity be) {
            be.setEntityId(EntityType.PIG, level.getRandom());
            be.setChanged();
            level.sendBlockUpdated(spawner, level.getBlockState(spawner), level.getBlockState(spawner), 3);
        }
        Block statue = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace("copper_golem_statue"));
        if (statue != Blocks.AIR) {
            level.setBlock(origin.offset(11, 0, 7), statue.defaultBlockState(), 3);
        }
        // Beacon (row 3, z+12) on a 3x3 iron base: levels 1 after the first 80-tick check.
        BlockPos beacon = origin.offset(0, 1, 12);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(beacon.offset(dx, -1, dz), Blocks.IRON_BLOCK.defaultBlockState(), 3);
            }
        }
        level.setBlock(beacon, Blocks.BEACON.defaultBlockState(), 3);
        level.setBlock(beacon.above(3), Blocks.LIME_STAINED_GLASS.defaultBlockState(), 3);
        player.setGameMode(GameType.SPECTATOR);
        player.teleportTo(level, origin.getX() + 0.5, origin.getY() + 3.2, origin.getZ() - 2.5, 0F, 30F);
        DevCheck.LOG.info("BER SCENE STAGED");
    }

    private static void doubleChest(ServerLevel level, BlockPos left, BlockState base) {
        // Facing south (towards the camera): the left half is east of the right half... place both and let the pair form.
        BlockState l = base.setValue(ChestBlock.FACING, Direction.SOUTH).setValue(ChestBlock.TYPE, ChestType.LEFT);
        BlockState r = base.setValue(ChestBlock.FACING, Direction.SOUTH).setValue(ChestBlock.TYPE, ChestType.RIGHT);
        level.setBlock(left.east(), l, 3);
        level.setBlock(left, r, 3);
        level.blockEvent(left, base.getBlock(), 1, 1);
        level.blockEvent(left.east(), base.getBlock(), 1, 1);
    }

    @Override
    public boolean tick(Minecraft mc, int worldTicks) {
        if (worldTicks == 160 || worldTicks == 230) {
            // Both pots wobble: A with the positive style (successful insert), B with the negative one.
            mc.getSingleplayerServer().execute(() -> {
                ServerLevel level = mc.getSingleplayerServer().overworld();
                level.blockEvent(potA, Blocks.DECORATED_POT, 1, DecoratedPotBlockEntity.WobbleStyle.POSITIVE.ordinal());
                level.blockEvent(potB, Blocks.DECORATED_POT, 1, DecoratedPotBlockEntity.WobbleStyle.NEGATIVE.ordinal());
            });
        }
        if (worldTicks == 164) {
            DevCheck.shot(mc);
        }
        if (worldTicks == 200) {
            DevCheck.shot(mc);
        }
        if (worldTicks == 233) {
            DevCheck.shot(mc);
        }
        if (worldTicks == 240) {
            mc.player.setXRot(-60F);
        }
        if (worldTicks == 250) {
            DevCheck.shot(mc);
        }
        return worldTicks >= 270;
    }
}
