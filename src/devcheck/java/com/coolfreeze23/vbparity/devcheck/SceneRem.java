package com.coolfreeze23.vbparity.devcheck;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Object text, dragon breath power and dialog bodies (VBP_SCENE=rem): inline sprites and heads in chat, powered and
 * plain dragon breath side by side, a long scrolling notice dialog, then the same dialog scrolled down.
 */
public class SceneRem implements DevScene {
    private BlockPos origin;
    private int shots;

    @Override
    public void stage(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(18000);
        this.origin = player.blockPosition();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                level.setBlock(this.origin.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 2);
                for (int dy = 0; dy < 8; dy++) {
                    level.setBlock(this.origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, this.origin.getX() + 0.5, this.origin.getY() + 1, this.origin.getZ() - 4.5, 0F, 10F);
        DevCheck.LOG.info("REM SCENE STAGED");
    }

    private static void run(Minecraft mc, String command) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            DevCheck.LOG.info("REM CMD {}", command);
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), command);
        });
    }

    private void shot(Minecraft mc, String what) {
        DevCheck.LOG.info("REM SHOT {} = {} (screen {})", ++this.shots, what, mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
        DevCheck.shot(mc);
    }

    private static String longText() {
        StringBuilder b = new StringBuilder();
        for (int i = 1; i <= 45; i++) {
            b.append("Line ").append(i).append(" of a long dialog body that should scroll.\\n");
        }
        return b.toString();
    }

    @Override
    public boolean tick(Minecraft mc, int t) {
        switch (t) {
            case 70 -> {
                run(mc, "tellraw @s [\"stone: \",{\"object\":\"atlas\",\"sprite\":\"block/stone\"},\" end\"]");
                run(mc, "tellraw @s [\"a\",{\"object\":\"atlas\",\"sprite\":\"block/stone\",\"bold\":true},\"b (bold)\"]");
                run(mc, "tellraw @s [\"head: \",{\"object\":\"player\",\"player\":\"Dev\"},\" speed: \",{\"object\":\"atlas\",\"atlas\":\"gui\",\"sprite\":\"mob_effect/speed\"}]");
                run(mc, "tellraw @s [\"unknown atlas: \",{\"object\":\"atlas\",\"atlas\":\"nope\",\"sprite\":\"x\"}]");
                run(mc, "tellraw @s {\"text\":\"red \",\"color\":\"red\",\"extra\":[{\"object\":\"atlas\",\"sprite\":\"block/diamond_block\"}]}");
            }
            case 80 -> mc.setScreen(new ChatScreen(""));
            case 90 -> this.shot(mc, "object text in chat");
            case 92 -> {
                mc.setScreen(null);
                run(mc, "particle minecraft:dragon_breath{power:3} ~-2 ~1 ~4 0.3 0.3 0.3 0.02 200 force");
                run(mc, "particle minecraft:dragon_breath ~2 ~1 ~4 0.3 0.3 0.3 0.02 200 force");
            }
            case 100 -> this.shot(mc, "dragon breath: power 3 left, plain right");
            case 104 -> run(mc, "dialog show @s {type:\"notice\",title:\"Long notice\",body:[{type:\"plain_message\",contents:\""
                + longText() + "\"},{type:\"plain_message\",contents:{text:\"click me\",click_event:{action:\"run_command\",command:\"/say hi\"}}}]}");
            case 120 -> this.shot(mc, "long dialog, top");
            case 122 -> {
                if (mc.screen != null) {
                    double cx = mc.screen.width / 2.0;
                    double cy = mc.screen.height / 2.0;
                    for (int i = 0; i < 30; i++) {
                        mc.screen.mouseScrolled(cx, cy, 0, -1);
                    }
                }
            }
            case 130 -> this.shot(mc, "long dialog, scrolled to the end");
            case 140 -> {
                return true;
            }
            default -> { }
        }
        return false;
    }
}
