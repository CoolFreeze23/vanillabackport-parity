package com.coolfreeze23.vbparity.devcheck;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.Markings;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * VBP_SCENE=babiesa: CL-11 part A babies next to their adults (horse with markings, donkey, mule, skeleton and zombie
 * horse, llama, trader llama, red and snow fox incl. sitting / sleeping / holding, axolotl, sniffer, happy ghast).
 */
public class SceneBabiesa implements DevScene {
    private static final List<String> MOBS = List.of(
        "horse", "donkey", "mule", "skeleton_horse", "zombie_horse", "llama", "trader_llama", "fox", "axolotl", "sniffer", "happy_ghast");

    @Override
    public void stage(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000);
        BlockPos origin = player.blockPosition();
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -8; dz <= 20; dz++) {
                level.setBlock(origin.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int dy = 0; dy < 14; dy++) {
                    level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        int n = 0;
        for (int i = 0; i < MOBS.size(); i++) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace(MOBS.get(i)));
            for (int baby = 0; baby < 2; baby++) {
                int x = -15 + i * 3;
                BlockPos at = origin.offset(x, 0, baby == 1 ? 4 : 9);
                Entity e = type.spawn(level, at, MobSpawnType.COMMAND);
                if (e == null) {
                    DevCheck.LOG.warn("could not spawn {}", MOBS.get(i));
                    continue;
                }
                n++;
                e.setYRot(180F);
                if (e instanceof Mob mob) {
                    mob.setNoAi(true);
                    mob.setYBodyRot(180F);
                    mob.setYHeadRot(180F);
                }
                if (baby == 1 && e instanceof AgeableMob ageable) {
                    ageable.setAge(-24000);
                }
                if (e instanceof Horse horse) {
                    try {
                        Method m = Horse.class.getDeclaredMethod("setVariantAndMarkings", Variant.class, Markings.class);
                        m.setAccessible(true);
                        m.invoke(horse, Variant.CHESTNUT, Markings.WHITE_DOTS);
                    } catch (ReflectiveOperationException ex) {
                        DevCheck.LOG.warn("horse markings", ex);
                    }
                } else if (e instanceof Llama llama && !llama.isTraderLlama()) {
                    llama.setVariant(Llama.Variant.CREAMY);
                }
            }
        }
        // Extra foxes: snow baby holding an item, sitting red baby, sleeping snow baby.
        for (int k = 0; k < 3; k++) {
            Fox fox = EntityType.FOX.spawn(level, origin.offset(-12 + k * 2, 0, 1), MobSpawnType.COMMAND);
            if (fox == null) {
                continue;
            }
            n++;
            fox.setNoAi(true);
            fox.setAge(-24000);
            fox.setYRot(180F);
            fox.setYBodyRot(180F);
            fox.setYHeadRot(180F);
            if (k == 0) {
                fox.setVariant(Fox.Type.SNOW);
                fox.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SWEET_BERRIES));
            } else if (k == 1) {
                fox.setSitting(true);
            } else {
                fox.setVariant(Fox.Type.SNOW);
                try {
                    Method m = Fox.class.getDeclaredMethod("setSleeping", boolean.class);
                    m.setAccessible(true);
                    m.invoke(fox, true);
                } catch (ReflectiveOperationException ex) {
                    DevCheck.LOG.warn("fox sleep", ex);
                }
            }
        }
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, origin.getX() + 0.5, origin.getY() + 3.2, origin.getZ() - 4.5, 0F, 22F);
        DevCheck.LOG.info("SCENE babiesa STAGED {} entities", n);
    }

    @Override
    public boolean tick(Minecraft mc, int worldTicks) {
        if (worldTicks == 140) {
            DevCheck.shot(mc);
        }
        if (worldTicks == 150) {
            mc.getSingleplayerServer().execute(() -> {
                ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                p.teleportTo(p.serverLevel(), p.getX() - 9.0, p.getY() - 1.6, p.getZ() + 3.0, 0F, 15F);
            });
        }
        if (worldTicks == 200) {
            DevCheck.shot(mc);
        }
        if (worldTicks == 210) {
            mc.getSingleplayerServer().execute(() -> {
                ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                p.teleportTo(p.serverLevel(), p.getX() + 12.0, p.getY(), p.getZ(), 0F, 15F);
            });
        }
        if (worldTicks == 260) {
            DevCheck.shot(mc);
        }
        if (worldTicks == 270) {
            mc.getSingleplayerServer().execute(() -> {
                ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                p.teleportTo(p.serverLevel(), p.getX() + 8.0, p.getY() + 1.0, p.getZ() - 1.0, 0F, 15F);
            });
        }
        if (worldTicks == 320) {
            DevCheck.shot(mc);
        }
        return worldTicks >= 330;
    }
}
