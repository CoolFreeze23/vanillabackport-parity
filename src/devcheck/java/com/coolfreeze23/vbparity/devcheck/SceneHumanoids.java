package com.coolfreeze23.vbparity.devcheck;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * VBP_SCENE=humanoids: CL-11 humanoid babies next to their adults (zombie, husk, drowned, zombie villager, villager,
 * piglin, zombified piglin), babies with armour, held items, a skull and an elytra; then every baby villager type.
 */
public class SceneHumanoids implements DevScene {
    static final float STEP = 1.6F;
    BlockPos origin;
    final List<double[]> shots = new ArrayList<>();

    static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    static ItemStack dyed(ItemStack stack, int rgb) {
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb, true));
        return stack;
    }

    Mob place(ServerLevel level, EntityType<?> type, int column, int row, boolean baby) {
        Mob mob = (Mob) type.create(level);
        double x = this.origin.getX() + 0.5 + column * STEP;
        double z = this.origin.getZ() + 4.5 + row * 3.0;
        mob.moveTo(x, this.origin.getY(), z, 180.0F, 0.0F);
        mob.setYHeadRot(180.0F);
        mob.setYBodyRot(180.0F);
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.setSilent(true);
        if (baby) {
            if (mob instanceof AgeableMob ageable) {
                ageable.setAge(-24000);
            } else {
                mob.setBaby(true);
            }
        }
        level.addFreshEntity(mob);
        return mob;
    }

    @Override
    public void stage(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000);
        this.origin = player.blockPosition();
        for (int dx = -4; dx <= 52; dx++) {
            for (int dz = -4; dz <= 12; dz++) {
                level.setBlock(this.origin.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int dy = 0; dy < 6; dy++) {
                    level.setBlock(this.origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        // Leaf roof: sky light 14 under it, so the undead do not burn (fire would hide the models).
        for (int dx = -4; dx <= 52; dx++) {
            for (int dz = 2; dz <= 7; dz++) {
                level.setBlock(this.origin.offset(dx, 5, dz), Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
            }
        }
        // Row 0: adult / baby pairs.
        Mob zombie = this.place(level, EntityType.ZOMBIE, 0, 0, false);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:iron_sword"));
        Mob zombieBaby = this.place(level, EntityType.ZOMBIE, 1, 0, true);
        zombieBaby.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:iron_sword"));
        zombieBaby.setItemSlot(EquipmentSlot.HEAD, item("minecraft:iron_helmet"));
        zombieBaby.setItemSlot(EquipmentSlot.CHEST, item("minecraft:iron_chestplate"));
        this.place(level, EntityType.HUSK, 2, 0, false);
        Mob huskBaby = this.place(level, EntityType.HUSK, 3, 0, true);
        huskBaby.setItemSlot(EquipmentSlot.LEGS, dyed(item("minecraft:leather_leggings"), DyeColor.RED.getTextureDiffuseColor()));
        huskBaby.setItemSlot(EquipmentSlot.FEET, item("minecraft:golden_boots"));
        ItemStack helmet = item("minecraft:diamond_helmet");
        helmet.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        huskBaby.setItemSlot(EquipmentSlot.HEAD, helmet);
        Mob drowned = this.place(level, EntityType.DROWNED, 4, 0, false);
        drowned.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:trident"));
        Mob drownedBaby = this.place(level, EntityType.DROWNED, 5, 0, true);
        drownedBaby.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:trident"));
        drownedBaby.setItemSlot(EquipmentSlot.HEAD, item("minecraft:turtle_helmet"));
        ZombieVillager zv = (ZombieVillager) this.place(level, EntityType.ZOMBIE_VILLAGER, 6, 0, false);
        zv.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.FARMER, 2));
        ZombieVillager zvBaby = (ZombieVillager) this.place(level, EntityType.ZOMBIE_VILLAGER, 7, 0, true);
        zvBaby.setVillagerData(new VillagerData(VillagerType.DESERT, VillagerProfession.NONE, 1));
        zvBaby.setItemSlot(EquipmentSlot.CHEST, item("minecraft:chainmail_chestplate"));
        zvBaby.setItemSlot(EquipmentSlot.HEAD, item("minecraft:netherite_helmet"));
        Villager villager = (Villager) this.place(level, EntityType.VILLAGER, 8, 0, false);
        villager.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.LIBRARIAN, 3));
        Villager villagerBaby = (Villager) this.place(level, EntityType.VILLAGER, 9, 0, true);
        villagerBaby.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));
        villagerBaby.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:bread"));
        Mob piglin = this.place(level, EntityType.PIGLIN, 10, 0, false);
        piglin.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:golden_sword"));
        ((Piglin) piglin).setImmuneToZombification(true);
        Mob piglinBaby = this.place(level, EntityType.PIGLIN, 11, 0, true);
        ((Piglin) piglinBaby).setImmuneToZombification(true);
        piglinBaby.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:golden_sword"));
        piglinBaby.setItemSlot(EquipmentSlot.HEAD, item("minecraft:golden_helmet"));
        ItemStack copperChest = item("minecraft:copper_chestplate");
        piglinBaby.setItemSlot(EquipmentSlot.CHEST, copperChest.isEmpty() ? item("minecraft:golden_chestplate") : copperChest);
        piglinBaby.setItemSlot(EquipmentSlot.LEGS, item("minecraft:golden_leggings"));
        this.place(level, EntityType.ZOMBIFIED_PIGLIN, 12, 0, false).setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:golden_sword"));
        Mob zpBaby = this.place(level, EntityType.ZOMBIFIED_PIGLIN, 13, 0, true);
        zpBaby.setItemSlot(EquipmentSlot.HEAD, item("minecraft:skeleton_skull"));
        zpBaby.setItemSlot(EquipmentSlot.CHEST, item("minecraft:elytra"));
        zpBaby.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:golden_sword"));
        // Columns 16..30: every baby villager biome type and one baby zombie villager per type.
        VillagerType[] types = {VillagerType.PLAINS, VillagerType.DESERT, VillagerType.JUNGLE, VillagerType.SAVANNA, VillagerType.SNOW,
            VillagerType.SWAMP, VillagerType.TAIGA};
        for (int i = 0; i < types.length; i++) {
            Villager v = (Villager) this.place(level, EntityType.VILLAGER, 16 + i, 0, true);
            v.setVillagerData(new VillagerData(types[i], VillagerProfession.NONE, 1));
            ZombieVillager z = (ZombieVillager) this.place(level, EntityType.ZOMBIE_VILLAGER, 24 + i, 0, true);
            z.setVillagerData(new VillagerData(types[i], VillagerProfession.NONE, 1));
        }
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        // Camera spots (x column centre, z offset, y offset, pitch).
        this.shots.add(new double[]{1.5, 0.6, 1.2, 12});
        this.shots.add(new double[]{5.5, 0.6, 1.2, 12});
        this.shots.add(new double[]{9.5, 0.6, 1.2, 12});
        this.shots.add(new double[]{12.5, 0.6, 1.2, 12});
        this.shots.add(new double[]{19.0, 0.6, 1.0, 10});
        this.shots.add(new double[]{27.0, 0.6, 1.0, 10});
        this.shots.add(new double[]{1.0, 1.7, 0.9, 10});
        this.shots.add(new double[]{11.0, 1.7, 0.9, 10});
        this.shots.add(new double[]{13.0, 4.6, 0.9, 10, 180});
        DevCheck.LOG.info("SCENE humanoids staged at {}", this.origin);
    }

    void moveCamera(Minecraft mc, double[] spot) {
        ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
        double x = this.origin.getX() + 0.5 + spot[0] * STEP;
        double z = this.origin.getZ() + 4.5 - 3.0 + spot[1];
        float yaw = spot.length > 4 ? (float) spot[4] : 0.0F;
        player.teleportTo(player.serverLevel(), x, this.origin.getY() + spot[2] - 1.62 + 0.5, z, yaw, (float) spot[3]);
    }

    @Override
    public boolean tick(Minecraft mc, int worldTicks) {
        mc.options.hideGui = true;
        int index = (worldTicks - 100) / 25;
        int phase = (worldTicks - 100) % 25;
        if (worldTicks < 100) {
            return false;
        }
        if (index >= this.shots.size()) {
            return true;
        }
        if (phase == 0) {
            double[] spot = this.shots.get(index);
            mc.getSingleplayerServer().execute(() -> this.moveCamera(mc, spot));
        } else if (phase == 20) {
            DevCheck.shot(mc);
        }
        return false;
    }
}
