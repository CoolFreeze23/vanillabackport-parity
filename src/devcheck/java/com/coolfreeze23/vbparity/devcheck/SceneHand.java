package com.coolfreeze23.vbparity.devcheck;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * First-person hand check (VBP_SCENE=hand). Each pose is shot with native_hand_animation on, then off:
 * empty hand with a charged crossbow in the off hand, goat horn being blown, blocking with a blocks_attacks stick,
 * a filled map without map_id.
 */
public class SceneHand implements DevScene {
    @Override
    public void stage(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000);
        BlockPos origin = player.blockPosition();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                level.setBlock(origin.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int dy = 0; dy < 6; dy++) {
                    level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        player.setGameMode(GameType.CREATIVE);
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
        player.setItemInHand(InteractionHand.OFF_HAND, crossbow);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.teleportTo(level, origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0F, 10F);
        DevCheck.LOG.info("HAND SCENE STAGED");
    }

    private static void server(Minecraft mc, String command) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
        });
    }

    private static void sw(boolean on) {
        ParityConfig.NATIVE_HAND_ANIMATION.set(on);
    }

    @Override
    public boolean tick(Minecraft mc, int t) {
        switch (t) {
            case 90 -> DevCheck.shot(mc);          // 1: empty hand + charged crossbow off hand, on
            case 91 -> sw(false);
            case 96 -> DevCheck.shot(mc);          // 2: same, off
            case 97 -> sw(true);
            case 100 -> {
                server(mc, "item replace entity @p weapon.offhand with air");
                server(mc, "item replace entity @p weapon.mainhand with goat_horn");
            }
            case 115 -> mc.options.keyUse.setDown(true);
            case 125 -> DevCheck.shot(mc);         // 3: goat horn blown, on
            case 126 -> sw(false);
            case 132 -> DevCheck.shot(mc);         // 4: goat horn blown, off
            case 133 -> {
                sw(true);
                mc.options.keyUse.setDown(false);
            }
            case 140 -> server(mc, "item replace entity @p weapon.mainhand with stick[blocks_attacks={}]");
            case 150 -> mc.options.keyUse.setDown(true);
            case 158 -> DevCheck.shot(mc);         // 5: blocking with a stick, on
            case 159 -> sw(false);
            case 165 -> DevCheck.shot(mc);         // 6: blocking with a stick, off
            case 166 -> {
                sw(true);
                mc.options.keyUse.setDown(false);
            }
            case 175 -> server(mc, "item replace entity @p weapon.mainhand with filled_map");
            case 185 -> DevCheck.shot(mc);         // 7: filled map without map_id, on
            case 186 -> sw(false);
            case 192 -> DevCheck.shot(mc);         // 8: same, off
            case 193 -> sw(true);
            default -> {
            }
        }
        if (t == 150 || t == 160) {
            DevCheck.LOG.info("HAND using={} anim={}", mc.player.isUsingItem(), mc.player.getMainHandItem().getUseAnimation());
        }
        return t >= 200;
    }
}
