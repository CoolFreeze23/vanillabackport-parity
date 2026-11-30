package com.coolfreeze23.vbparity.devcheck;

import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import com.coolfreeze23.vbparity.vui.screen.world.InWorldGameRulesScreen;
import com.coolfreeze23.vbparity.vui.screen.world.NativeChatAbilities;
import com.coolfreeze23.vbparity.vui.screen.world.RestrictionsScreen;
import com.coolfreeze23.vbparity.vui.screen.world.WorldOptionsScreen;
import com.coolfreeze23.vbparity.vui.sound.UiSounds;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/**
 * Second client-UI round (VBP_SCENE=ui2): one screenshot of each new native screen — title and pause icon rows, the
 * in-world Options with World Options, World Options, the in-world game rule editor, Restrictions, Statistics tabs,
 * an advancement hover, the book editor and signing screen, standing and wall sign editing, a restored chat draft,
 * the smithing error from the server flag, the stonecutter list, a horse inventory, Music & Sounds with the UI slider.
 */
public class SceneUi2 implements DevScene {
    private BlockPos origin;
    private int shots;

    @Override
    public void stage(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000);
        this.origin = player.blockPosition();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                level.setBlock(this.origin.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int dy = 0; dy < 6; dy++) {
                    level.setBlock(this.origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        level.setBlock(this.origin.offset(2, 0, 2), Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8), 3);
        level.setBlock(this.origin.offset(3, 0, 3), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(this.origin.offset(3, 0, 2), Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH), 3);
        level.setBlock(this.origin.offset(1, 0, 1), Blocks.SMITHING_TABLE.defaultBlockState(), 3);
        level.setBlock(this.origin.offset(-1, 0, 1), Blocks.STONECUTTER.defaultBlockState(), 3);
        player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
            "advancement grant @s only minecraft:story/root");
        player.setGameMode(GameType.CREATIVE);
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
        book.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(
            Filterable.passThrough("A page typed into the native book editor. It wraps at 114 pixels like the current game and keeps fourteen lines."),
            Filterable.passThrough("Second page"))));
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, this.origin.getX() + 0.5, this.origin.getY() + 1, this.origin.getZ() + 0.5, 0F, 10F);
        Horse horse = EntityType.HORSE.create(level);
        horse.moveTo(this.origin.getX() - 2.5, this.origin.getY(), this.origin.getZ() + 2.5);
        horse.setTamed(true);
        horse.setNoAi(true);
        level.addFreshEntity(horse);
        DevCheck.LOG.info("UI2 SCENE STAGED uiSource={}", UiSounds.UI);
    }

    private void shot(Minecraft mc, String what) {
        DevCheck.LOG.info("UI2 SHOT {} = {} (screen {})", ++this.shots, what, mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
        DevCheck.shot(mc);
    }

    private static void onServer(Minecraft mc, java.util.function.Consumer<ServerPlayer> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void hover(Minecraft mc, double guiX, double guiY) {
        try {
            double scale = mc.getWindow().getGuiScale();
            Field x = MouseHandler.class.getDeclaredField("xpos");
            Field y = MouseHandler.class.getDeclaredField("ypos");
            x.setAccessible(true);
            y.setAccessible(true);
            x.setDouble(mc.mouseHandler, guiX * scale);
            y.setDouble(mc.mouseHandler, guiY * scale);
        } catch (ReflectiveOperationException e) {
            DevCheck.LOG.warn("could not place the mouse", e);
        }
    }

    /** Puts the mouse over the selected advancement tab's root widget. */
    private static void hoverAdvancementRoot(Minecraft mc) {
        try {
            Screen screen = mc.screen;
            Field tabField = AdvancementsScreen.class.getDeclaredField("selectedTab");
            tabField.setAccessible(true);
            Object tab = tabField.get(screen);
            if (tab == null) {
                DevCheck.LOG.warn("UI2 no advancement tab");
                return;
            }
            Field sx = tab.getClass().getDeclaredField("scrollX");
            Field sy = tab.getClass().getDeclaredField("scrollY");
            Field widgets = tab.getClass().getDeclaredField("widgets");
            sx.setAccessible(true);
            sy.setAccessible(true);
            widgets.setAccessible(true);
            Object widget = ((Map<?, ?>) widgets.get(tab)).values().iterator().next();
            int wx = (int) widget.getClass().getMethod("getX").invoke(widget);
            int wy = (int) widget.getClass().getMethod("getY").invoke(widget);
            int left = (screen.width - 252) / 2;
            int top = (screen.height - 140) / 2;
            hover(mc, left + 9 + Math.floor(sx.getDouble(tab)) + wx + 13, top + 18 + Math.floor(sy.getDouble(tab)) + wy + 13);
        } catch (ReflectiveOperationException e) {
            DevCheck.LOG.warn("UI2 advancement hover failed", e);
        }
    }

    private static void openChat(Minecraft mc, String prefix) {
        try {
            Method open = Minecraft.class.getDeclaredMethod("openChatScreen", String.class);
            open.setAccessible(true);
            open.invoke(mc, prefix);
        } catch (ReflectiveOperationException e) {
            DevCheck.LOG.warn("UI2 openChatScreen failed", e);
        }
    }

    @Override
    public boolean tick(Minecraft mc, int t) {
        switch (t) {
            case 80 -> mc.setScreen(new TitleScreen());
            case 90 -> this.shot(mc, "title screen icon row");
            case 92 -> mc.setScreen(new PauseScreen(true));
            case 100 -> this.shot(mc, "pause menu icon row");
            case 102 -> mc.setScreen(new OptionsScreen(new PauseScreen(true), mc.options));
            case 110 -> this.shot(mc, "options in world: World Options button");
            case 112 -> mc.setScreen(new WorldOptionsScreen(new PauseScreen(true), mc.level));
            case 120 -> this.shot(mc, "world options");
            case 122 -> mc.setScreen(new InWorldGameRulesScreen(mc.player.connection, new PauseScreen(true)));
            case 135 -> this.shot(mc, "in-world game rules");
            case 136 -> {
                for (var child : mc.screen.children()) {
                    if (child instanceof net.minecraft.client.gui.components.EditBox box) {
                        box.setValue("damage");
                    }
                }
            }
            case 139 -> this.shot(mc, "game rules filtered by \"damage\"");
            case 141 -> mc.setScreen(new RestrictionsScreen(new PauseScreen(true), NativeChatAbilities.compute(mc)));
            case 146 -> this.shot(mc, "restrictions");
            case 147 -> mc.setScreen(new StatsScreen(new PauseScreen(true), mc.player.getStats()));
            case 149 -> this.shot(mc, "statistics loading");
            case 165 -> this.shot(mc, "statistics tabs");
            case 175 -> mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements()));
            case 182 -> hoverAdvancementRoot(mc);
            case 195 -> this.shot(mc, "advancement hover (wrapped title, shadowed description)");
            case 197 -> mc.setScreen(new BookEditScreen(mc.player, mc.player.getMainHandItem(), InteractionHand.MAIN_HAND));
            case 205 -> this.shot(mc, "book editor");
            case 207 -> {
                for (var child : mc.screen.children()) {
                    if (child instanceof net.minecraft.client.gui.components.Button button
                        && button.getMessage().getString().equals(Component.translatable("book.signButton").getString())) {
                        button.onPress();
                    }
                }
            }
            case 215 -> this.shot(mc, "book signing screen");
            case 217 -> {
                mc.setScreen(null);
                if (mc.level.getBlockEntity(this.origin.offset(2, 0, 2)) instanceof SignBlockEntity sign) {
                    mc.setScreen(new SignEditScreen(sign, true, false));
                }
            }
            case 225 -> this.shot(mc, "standing sign edit");
            case 227 -> {
                mc.setScreen(null);
                if (mc.level.getBlockEntity(this.origin.offset(3, 0, 2)) instanceof SignBlockEntity sign) {
                    mc.setScreen(new SignEditScreen(sign, true, false));
                }
            }
            case 235 -> this.shot(mc, "wall sign edit");
            case 237 -> {
                mc.setScreen(null);
                openChat(mc, "");
            }
            case 240 -> {
                if (mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen) {
                    for (var child : mc.screen.children()) {
                        if (child instanceof net.minecraft.client.gui.components.EditBox box) {
                            box.setValue("an unsent chat line");
                        }
                    }
                }
            }
            // Interrupted by another screen: the line stays as the draft.
            case 242 -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            case 244 -> mc.setScreen(null);
            case 246 -> openChat(mc, "");
            case 252 -> this.shot(mc, "chat draft restored (grey italic)");
            case 254 -> {
                mc.setScreen(null);
                onServer(mc, p -> {
                    BlockPos at = this.origin.offset(1, 0, 1);
                    p.openMenu(new SimpleMenuProvider((id, inv, pl) -> {
                        SmithingMenu menu = new SmithingMenu(id, inv, ContainerLevelAccess.create(p.level(), at));
                        return menu;
                    }, Component.translatable("container.upgrade")));
                    p.containerMenu.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
                    p.containerMenu.getSlot(1).set(new ItemStack(Items.DIAMOND_SWORD));
                    p.containerMenu.getSlot(2).set(new ItemStack(Items.GOLD_INGOT));
                    p.containerMenu.broadcastChanges();
                });
            }
            case 264 -> this.shot(mc, "smithing error icon (server flag)");
            case 266 -> {
                if (mc.player.containerMenu instanceof SmithingMenu menu) {
                    DevCheck.LOG.info("UI2 SMITHING serverFlag={} error={}", ((com.coolfreeze23.vbparity.vui.menu.SmithingErrorHolder) menu).vbp$hasServerRecipeError(),
                        ((com.coolfreeze23.vbparity.vui.menu.SmithingErrorHolder) menu).vbp$hasRecipeError());
                }
                mc.player.closeContainer();
                onServer(mc, p -> {
                    p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new StonecutterMenu(id, inv, ContainerLevelAccess.create(p.level(), this.origin.offset(-1, 0, 1))),
                        Component.translatable("container.stonecutter")));
                    ((StonecutterMenu) p.containerMenu).container.setItem(0, new ItemStack(Items.STONE, 16));
                    p.containerMenu.broadcastChanges();
                });
            }
            case 276 -> {
                this.shot(mc, "stonecutter recipes");
                if (mc.player.containerMenu instanceof StonecutterMenu menu) {
                    DevCheck.LOG.info("UI2 STONECUTTER client list={} recipes={}", NativeMenus.clientStonecutterRecipes == null ? "null" : NativeMenus.clientStonecutterRecipes.size(),
                        menu.getRecipes().stream().map(h -> h.id().getPath()).toList());
                }
            }
            case 278 -> {
                mc.player.closeContainer();
                onServer(mc, p -> {
                    var horses = p.serverLevel().getEntitiesOfClass(Horse.class, p.getBoundingBox().inflate(8));
                    if (!horses.isEmpty()) {
                        horses.get(0).openCustomInventoryScreen(p);
                    }
                });
            }
            case 288 -> this.shot(mc, "horse inventory (saddle and armour slots by tag)");
            case 290 -> {
                mc.player.closeContainer();
                mc.setScreen(new SoundOptionsScreen(new PauseScreen(true), mc.options));
            }
            case 298 -> this.shot(mc, "music and sounds with the UI slider");
            case 300 -> mc.setScreen(null);
            default -> {
            }
        }
        return t >= 305;
    }
}
