package com.coolfreeze23.vbparity.vui;

import com.blackgear.platform.core.networking.PayloadContext;
import com.blackgear.vanillabackport.common.api.modules.bundle_ui.BundleFeatures;
import com.blackgear.vanillabackport.common.api.modules.bundle_ui.ModernBundle;
import com.blackgear.vanillabackport.core.network.ServerboundSelectBundleItemPacket;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vui.menu.NativeGameRules;
import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import com.coolfreeze23.vbparity.vui.menu.NativeWorldSettings;
import com.coolfreeze23.vbparity.vui.menu.SmithingErrorHolder;
import com.coolfreeze23.vbparity.vui.sound.UiSounds;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.HorseInventoryMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** Second client-UI round: menu data, game rule packets, UI sound category, bundle selection. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class Vui2GameTests {
    private static final String T = "misc_platform";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** A fake player in the player list whose sent packets are recorded; {@code channels} = it has the add-on. */
    static final class Capture implements AutoCloseable {
        final List<Packet<?>> packets = new ArrayList<>();
        final List<Component> messages = new ArrayList<>();
        final ServerPlayer player;
        private final List<ServerPlayer> players;

        @SuppressWarnings("unchecked")
        Capture(ServerLevel level, Vec3 at, boolean channels) {
            this(level, at, channels, 0);
        }

        /** {@code permission}: the player's permission level (the GameTest server gives operators level 0). */
        Capture(ServerLevel level, Vec3 at, boolean channels, int permission) {
            GameProfile profile = new GameProfile(UUID.randomUUID(), "vbp-ui2-" + (channels ? "mod" : "van"));
            this.player = new FakePlayer(level, profile) {
                @Override
                public void sendSystemMessage(Component component) {
                    Capture.this.messages.add(component);
                }

                @Override
                public boolean hasPermissions(int level) {
                    return permission >= level;
                }

                @Override
                public void sendSystemMessage(Component component, boolean bypassHiddenChat) {
                    Capture.this.messages.add(component);
                }
            };
            this.player.setPos(at);
            this.player.connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), this.player,
                CommonListenerCookie.createInitial(profile, false)) {
                @Override
                public void send(Packet<?> packet, @Nullable PacketSendListener listener) {
                    Capture.this.packets.add(UiSounds.forReceiver(packet, () -> channels));
                }

                @Override
                public boolean hasChannel(ResourceLocation payloadId) {
                    return channels;
                }

                @Override
                public boolean hasChannel(CustomPacketPayload.Type<?> type) {
                    return channels;
                }
            };
            try {
                java.lang.reflect.Field field = PlayerList.class.getDeclaredField("players");
                field.setAccessible(true);
                this.players = (List<ServerPlayer>) field.get(level.getServer().getPlayerList());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            this.players.add(this.player);
        }

        <T> List<T> of(Class<T> type) {
            List<T> out = new ArrayList<>();
            for (Packet<?> packet : this.packets) {
                if (type.isInstance(packet)) {
                    out.add(type.cast(packet));
                }
            }
            return out;
        }

        <T extends CustomPacketPayload> List<T> payloads(Class<T> type) {
            List<T> out = new ArrayList<>();
            for (ClientboundCustomPayloadPacket packet : this.of(ClientboundCustomPayloadPacket.class)) {
                if (type.isInstance(packet.payload())) {
                    out.add(type.cast(packet.payload()));
                }
            }
            return out;
        }

        @Override
        public void close() {
            this.players.remove(this.player);
        }
    }

    // ------------------------------------------------------------------ smithing

    private static SmithingMenu smithing(GameTestHelper helper, Player player) {
        return new SmithingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1))));
    }

    /** Native SmithingMenu.hasRecipeError: template + base + addition with no result is an error; a valid recipe isn't. */
    @GameTest(template = T)
    public static void vui2_smithing_error_flag(GameTestHelper helper) {
        try (Capture capture = new Capture(helper.getLevel(), helper.absoluteVec(new Vec3(1.5, 2, 1.5)), true)) {
            SmithingMenu menu = smithing(helper, capture.player);
            SmithingErrorHolder holder = (SmithingErrorHolder) menu;
            menu.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
            menu.getSlot(1).set(new ItemStack(Items.DIAMOND_SWORD));
            menu.getSlot(2).set(new ItemStack(Items.GOLD_INGOT));
            check(!menu.getSlot(3).hasItem(), "no result for a gold ingot addition");
            check(holder.vbp$hasRecipeError(), "three inputs and no result: native sets hasRecipeError");
            check(!capture.payloads(NativeMenus.SmithingError.class).isEmpty()
                && capture.payloads(NativeMenus.SmithingError.class).get(capture.payloads(NativeMenus.SmithingError.class).size() - 1).error(),
                "the flag goes to a client with the add-on");
            menu.getSlot(2).set(new ItemStack(Items.NETHERITE_INGOT));
            check(menu.getSlot(3).hasItem(), "netherite upgrade result");
            check(!holder.vbp$hasRecipeError(), "a valid recipe clears hasRecipeError");
            menu.getSlot(2).set(ItemStack.EMPTY);
            check(!holder.vbp$hasRecipeError(), "a missing input is no error");
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void vui2_smithing_error_switch_off(GameTestHelper helper) {
        ParityConfig.NATIVE_MENU_DATA.set(false);
        try (Capture capture = new Capture(helper.getLevel(), helper.absoluteVec(new Vec3(1.5, 2, 1.5)), true)) {
            SmithingMenu menu = smithing(helper, capture.player);
            menu.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
            menu.getSlot(1).set(new ItemStack(Items.DIAMOND_SWORD));
            menu.getSlot(2).set(new ItemStack(Items.GOLD_INGOT));
            check(!((SmithingErrorHolder) menu).vbp$hasServerRecipeError(), "switch off: no server flag (1.21.1 computes it on the client)");
            check(capture.payloads(NativeMenus.SmithingError.class).isEmpty(), "switch off: nothing sent");
        } finally {
            ParityConfig.NATIVE_MENU_DATA.set(true);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ stonecutter

    /** An item the test level doesn't enable (an experiment's item), or null. */
    @Nullable
    private static net.minecraft.world.item.Item disabledItem(ServerLevel level) {
        for (net.minecraft.world.item.Item item : BuiltInRegistries.ITEM) {
            if (!item.isEnabled(level.enabledFeatures())) {
                return item;
            }
        }
        return null;
    }

    /**
     * Native StonecutterMenu: the shared list (recipe-id order, no recipe with a disabled ingredient or result) for a
     * player with the add-on, sent with the recipes; a stonecutting recipe whose result is an item of a disabled
     * experiment gets no button (1.21.1 lists it and refuses the result).
     */
    @GameTest(template = T)
    public static void vui2_stonecutter_native_list(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var manager = level.getServer().getRecipeManager();
        List<RecipeHolder<StonecutterRecipe>> nativeList = NativeMenus.nativeList(manager, level.enabledFeatures());
        check(!nativeList.isEmpty(), "stonecutter recipes listed");
        for (int i = 1; i < nativeList.size(); i++) {
            check(nativeList.get(i - 1).id().compareTo(nativeList.get(i).id()) < 0, "native list is in recipe-id order");
        }
        check(NativeMenus.nativeList(manager, net.minecraft.world.flag.FeatureFlagSet.of()).isEmpty(), "nothing is listed when no feature is enabled");
        ItemStack input = new ItemStack(Items.STONE);
        net.minecraft.world.item.Item disabled = disabledItem(level);
        java.util.Collection<RecipeHolder<?>> original = new ArrayList<>(manager.getRecipes());
        ResourceLocation extraId = ResourceLocation.fromNamespaceAndPath("vbparity", "test_disabled_result_from_stone_stonecutting");
        if (disabled != null) {
            List<RecipeHolder<?>> withExtra = new ArrayList<>(original);
            withExtra.add(new RecipeHolder<>(extraId,
                new StonecutterRecipe("", net.minecraft.world.item.crafting.Ingredient.of(Items.STONE), new ItemStack(disabled))));
            manager.replaceRecipes(withExtra);
        }
        try (Capture modded = new Capture(level, helper.absoluteVec(new Vec3(1.5, 2, 1.5)), true);
             Capture vanilla = new Capture(level, helper.absoluteVec(new Vec3(1.5, 2, 1.5)), false)) {
            List<RecipeHolder<StonecutterRecipe>> list = NativeMenus.nativeList(manager, level.enabledFeatures());
            StonecutterMenu nativeMenu = new StonecutterMenu(1, modded.player.getInventory(), ContainerLevelAccess.NULL);
            nativeMenu.container.setItem(0, input.copy());
            List<ResourceLocation> expected = NativeMenus.selectByInput(list, input).stream().map(RecipeHolder::id).toList();
            List<ResourceLocation> got = nativeMenu.getRecipes().stream().map(RecipeHolder::id).toList();
            check(got.equals(expected), "add-on client menu uses the native list: " + got + " vs " + expected);
            if (disabled != null) {
                check(!got.contains(extraId), "a recipe with a disabled result gets no button (" + disabled + ")");
                StonecutterMenu legacyMenu = new StonecutterMenu(2, vanilla.player.getInventory(), ContainerLevelAccess.NULL);
                legacyMenu.container.setItem(0, input.copy());
                check(legacyMenu.getRecipes().stream().anyMatch(h -> h.id().equals(extraId)), "a vanilla client still has the 1.21.1 button");
            } else {
                level.getServer().sendSystemMessage(Component.literal("vui2_stonecutter_native_list: no disabled item, filter case skipped"));
            }
            check(nativeMenu.clickMenuButton(modded.player, 0), "button 0 accepted");
            check(ItemStack.isSameItem(nativeMenu.getSlot(1).getItem(),
                NativeMenus.selectByInput(list, input).get(0).value().getResultItem(level.registryAccess())), "button 0 makes the native list's first recipe");
            NativeMenus.onDatapackSync(new net.neoforged.neoforge.event.OnDatapackSyncEvent(level.getServer().getPlayerList(), modded.player));
            List<NativeMenus.StonecutterRecipes> sent = modded.payloads(NativeMenus.StonecutterRecipes.class);
            check(sent.size() == 1 && sent.get(0).entries().size() == list.size(), "the recipe list is sent on datapack sync");
            NativeMenus.onDatapackSync(new net.neoforged.neoforge.event.OnDatapackSyncEvent(level.getServer().getPlayerList(), vanilla.player));
            check(vanilla.payloads(NativeMenus.StonecutterRecipes.class).isEmpty(), "not to vanilla clients");
        } finally {
            if (disabled != null) {
                manager.replaceRecipes(original);
            }
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void vui2_stonecutter_switch_off(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ParityConfig.NATIVE_MENU_DATA.set(false);
        try (Capture modded = new Capture(level, helper.absoluteVec(new Vec3(1.5, 2, 1.5)), true)) {
            check(NativeMenus.listFor(modded.player, level) == null, "switch off: no native list for the menu");
            NativeMenus.onDatapackSync(new net.neoforged.neoforge.event.OnDatapackSyncEvent(level.getServer().getPlayerList(), modded.player));
            check(modded.payloads(NativeMenus.StonecutterRecipes.class).isEmpty(), "switch off: nothing sent");
        } finally {
            ParityConfig.NATIVE_MENU_DATA.set(true);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ mounts

    private static final TagKey<EntityType<?>> SADDLE = NativeMenus.CAN_EQUIP_SADDLE;

    /** Rebinds #can_equip_saddle for one call (llama in, horse out), then restores every entity-type tag. */
    @SuppressWarnings("unchecked")
    private static void withSaddleTag(Runnable body) {
        MappedRegistry<EntityType<?>> registry = (MappedRegistry<EntityType<?>>) (Object) BuiltInRegistries.ENTITY_TYPE;
        Map<TagKey<EntityType<?>>, List<Holder<EntityType<?>>>> original = new HashMap<>();
        registry.getTags().forEach(pair -> original.put(pair.getFirst(), pair.getSecond().stream().toList()));
        Map<TagKey<EntityType<?>>, List<Holder<EntityType<?>>>> changed = new HashMap<>(original);
        List<Holder<EntityType<?>>> saddle = new ArrayList<>(original.getOrDefault(SADDLE, List.of()));
        saddle.removeIf(h -> h.value() == EntityType.HORSE);
        saddle.add(EntityType.LLAMA.builtInRegistryHolder());
        changed.put(SADDLE, saddle);
        registry.bindTags(changed);
        try {
            body.run();
        } finally {
            registry.bindTags(original);
        }
    }

    private static <T extends AbstractHorse> T tamedAdult(GameTestHelper helper, EntityType<T> type) {
        T horse = helper.spawn(type, new net.minecraft.core.BlockPos(1, 2, 1));
        horse.setTamed(true);
        horse.setAge(0);
        return horse;
    }

    /** Native HorseInventoryMenu: the saddle slot follows #can_equip_saddle (1.21.1: isSaddleable, never for llamas). */
    @GameTest(template = T)
    public static void vui2_saddle_slot_by_tag(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        AbstractHorse horse = tamedAdult(helper, EntityType.HORSE);
        AbstractHorse llama = tamedAdult(helper, EntityType.LLAMA);
        HorseInventoryMenu horseMenu = new HorseInventoryMenu(1, player.getInventory(), horse.getInventory(), horse, 0);
        HorseInventoryMenu llamaMenu = new HorseInventoryMenu(2, player.getInventory(), llama.getInventory(), llama, 0);
        check(horseMenu.getSlot(0).isActive(), "a tamed adult horse has a saddle slot");
        check(!llamaMenu.getSlot(0).isActive(), "a llama has none (not in the tag)");
        withSaddleTag(() -> {
            check(!horseMenu.getSlot(0).isActive(), "a horse removed from #can_equip_saddle has no saddle slot");
            check(llamaMenu.getSlot(0).isActive(), "a llama added to #can_equip_saddle gets one (native canUseSlot is true for llamas)");
            check(llamaMenu.getSlot(0).mayPlace(new ItemStack(Items.SADDLE)), "and takes a saddle");
        });
        horse.setAge(-24000);
        check(!horseMenu.getSlot(0).isActive(), "a foal can't use the saddle slot");
        helper.succeed();
    }

    // ------------------------------------------------------------------ game rules

    /** Native sendGameRuleValues / handleSetGameRule over the add-on's payloads. */
    @GameTest(template = T)
    public static void vui2_game_rule_packets(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PlayerList list = level.getServer().getPlayerList();
        GameRules rules = level.getGameRules();
        boolean keep = rules.getBoolean(GameRules.RULE_KEEPINVENTORY);
        int tick = rules.getInt(GameRules.RULE_RANDOMTICKING);
        try (Capture op = new Capture(level, helper.absoluteVec(new Vec3(1.5, 2, 1.5)), true, 2);
             Capture guest = new Capture(level, helper.absoluteVec(new Vec3(1.5, 2, 1.5)), true)) {
            list.op(op.player.getGameProfile());
            try {
                check(NativeGameRules.sendValues(guest.player) == null, "no values without game-master permission");
                Map<String, String> values = NativeGameRules.sendValues(op.player);
                check(values != null && Boolean.toString(keep).equals(values.get("keepInventory")), "values carry keepInventory");
                List<NativeGameRules.Values> sent = op.payloads(NativeGameRules.Values.class);
                check(sent.size() == 1 && sent.get(0).values().equals(values), "the values go to the client");
                check(NativeGameRules.handleSet(guest.player, new NativeGameRules.SetRules(List.of(new NativeGameRules.Entry("keepInventory", Boolean.toString(!keep))))) == 0,
                    "a non-operator can't set rules");
                check(rules.getBoolean(GameRules.RULE_KEEPINVENTORY) == keep, "rule unchanged by a non-operator");
                int changed = NativeGameRules.handleSet(op.player, new NativeGameRules.SetRules(List.of(
                    new NativeGameRules.Entry("keepInventory", Boolean.toString(!keep)),
                    new NativeGameRules.Entry("randomTickSpeed", "notanumber"),
                    new NativeGameRules.Entry("vbparity_no_such_rule", "1"))));
                check(changed == 1, "one valid change applied, got " + changed);
                check(rules.getBoolean(GameRules.RULE_KEEPINVENTORY) == !keep, "keepInventory set");
                check(rules.getInt(GameRules.RULE_RANDOMTICKING) == tick, "an unparsable value is ignored");
                boolean announced = op.messages.stream().anyMatch(m -> m.getContents() instanceof TranslatableContents t
                    && t.getKey().equals("commands.gamerule.set") && "keep_inventory".equals(String.valueOf(t.getArgs()[0])));
                check(announced, "operators are told with the rule's current id");
                ParityConfig.NATIVE_WORLD_OPTIONS.set(false);
                try {
                    check(NativeGameRules.sendValues(op.player) == null, "switch off: no answer");
                } finally {
                    ParityConfig.NATIVE_WORLD_OPTIONS.set(true);
                }
            } finally {
                list.deop(op.player.getGameProfile());
            }
        } finally {
            rules.getRule(GameRules.RULE_KEEPINVENTORY).set(keep, level.getServer());
        }
        helper.succeed();
    }

    /** Native WorldData.setAllowCommands (World Options → Allow Cheats) changes the saved world setting. */
    @GameTest(template = T)
    public static void vui2_world_allow_commands(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        boolean before = server.getWorldData().isAllowCommands();
        try {
            check(NativeWorldSettings.setAllowCommands(server, !before), "the world data takes the setting");
            check(server.getWorldData().isAllowCommands() == !before, "allowCommands flipped");
        } finally {
            NativeWorldSettings.setAllowCommands(server, before);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ UI sounds

    /** Native SoundSource.UI exists (name "ui", after VOICE); /playsound ... ui reaches add-on clients as UI, others as MASTER. */
    @GameTest(template = T)
    public static void vui2_ui_sound_category(GameTestHelper helper) {
        SoundSource ui = UiSounds.UI;
        check(ui != null, "SoundSource.UI exists");
        check(ui.getName().equals("ui") && ui.ordinal() == SoundSource.VOICE.ordinal() + 1, "UI is \"ui\", right after VOICE");
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        try (Capture modded = new Capture(level, at, true); Capture vanilla = new Capture(level, at, false)) {
            var source = level.getServer().createCommandSourceStack().withPosition(at).withLevel(level).withSuppressedOutput();
            level.getServer().getCommands().performPrefixedCommand(source,
                "playsound minecraft:ui.button.click ui " + modded.player.getGameProfile().getName());
            level.getServer().getCommands().performPrefixedCommand(source,
                "playsound minecraft:ui.button.click ui " + vanilla.player.getGameProfile().getName());
            List<ClientboundSoundPacket> mine = modded.of(ClientboundSoundPacket.class);
            List<ClientboundSoundPacket> theirs = vanilla.of(ClientboundSoundPacket.class);
            check(mine.size() == 1 && mine.get(0).getSource() == ui, "add-on client gets the UI category");
            check(theirs.size() == 1 && theirs.get(0).getSource() == SoundSource.MASTER, "vanilla client gets MASTER");
            level.getServer().getCommands().performPrefixedCommand(source, "stopsound " + vanilla.player.getGameProfile().getName() + " ui");
            List<ClientboundStopSoundPacket> stops = vanilla.of(ClientboundStopSoundPacket.class);
            check(stops.size() == 1 && stops.get(0).getSource() == SoundSource.MASTER, "stopsound ui reaches a vanilla client as MASTER");
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ bundles

    /**
     * Native ServerboundSelectBundleItemPacket → AbstractContainerMenu.setSelectedBundleItemIndex: VB's payload of the
     * same shape selects the item in the menu slot (toggle: the same index again or an out-of-range one clears it), an
     * out-of-range slot is ignored, and the selected item is the one taken out.
     */
    @GameTest(template = T)
    public static void vui2_bundle_select_item(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            ItemStack bundle = new ItemStack(Items.BUNDLE);
            BundleContents.Mutable contents = new BundleContents.Mutable(BundleContents.EMPTY);
            contents.tryInsert(new ItemStack(Items.DIRT, 4));
            contents.tryInsert(new ItemStack(Items.STONE, 4));
            contents.tryInsert(new ItemStack(Items.SAND, 4));
            bundle.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
            player.getInventory().setItem(9, bundle);
            int slot = player.inventoryMenu.slots.stream().filter(s -> s.container == player.getInventory() && s.getContainerSlot() == 9).findFirst().orElseThrow().index;
            PayloadContext context = new PayloadContext() {
                @Override
                public Player player() {
                    return player;
                }

                @Override
                public CompletableFuture<Void> enqueueWork(Runnable runnable) {
                    runnable.run();
                    return CompletableFuture.completedFuture(null);
                }

                @Override
                public <T> CompletableFuture<T> enqueueWork(Supplier<T> supplier) {
                    return CompletableFuture.completedFuture(supplier.get());
                }
            };
            ServerboundSelectBundleItemPacket.handler(new ServerboundSelectBundleItemPacket(slot, 1), context);
            ItemStack held = player.inventoryMenu.getSlot(slot).getItem();
            check(((ModernBundle) (Object) held.get(DataComponents.BUNDLE_CONTENTS)).getSelectedItem() == 1, "item 1 selected");
            ServerboundSelectBundleItemPacket.handler(new ServerboundSelectBundleItemPacket(999, 0), context);
            check(((ModernBundle) (Object) player.inventoryMenu.getSlot(slot).getItem().get(DataComponents.BUNDLE_CONTENTS)).getSelectedItem() == 1,
                "an out-of-range slot is ignored");
            BundleContents.Mutable taking = new BundleContents.Mutable(player.inventoryMenu.getSlot(slot).getItem().get(DataComponents.BUNDLE_CONTENTS));
            ItemStack removed = taking.removeOne();
            check(removed != null && removed.is(Items.STONE), "the selected item (index 1, stone) is taken out, got " + removed);
            ServerboundSelectBundleItemPacket.handler(new ServerboundSelectBundleItemPacket(slot, 1), context);
            check(((ModernBundle) (Object) player.inventoryMenu.getSlot(slot).getItem().get(DataComponents.BUNDLE_CONTENTS)).getSelectedItem() == -1,
                "selecting the same index again clears it");
            check(BundleFeatures.onBundleUpdate(), "VB modern bundles on");
        } finally {
            player.discard();
        }
        helper.succeed();
    }
}
