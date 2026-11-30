package com.coolfreeze23.vbparity.vui.menu;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Native 26.2 menu data the 1.21.1 protocol lacks, sent as optional payloads so vanilla clients and servers still
 * connect (switch native_menu_data):
 * <ul>
 * <li>SmithingMenu.hasRecipeError: native keeps it in a server data slot (template, base and addition present, no
 * result). A data slot can't be added (a 1.21.1 client's smithing menu has none), so the value goes in
 * {@code vbparity:smithing_error} to clients with the channel; others keep computing it locally like 1.21.1.</li>
 * <li>Stonecutter recipes: native RecipeManager.finalizeRecipeLoading builds one recipe list (recipe-id order, recipes
 * with disabled ingredients or results left out) and sends it to the client in ClientboundUpdateRecipesPacket; both
 * menus select by input from that list, so the button index means the same recipe on both sides. 1.21.1 sorts each
 * input's recipes by the result's description id instead. A server menu uses the native list for players with the
 * {@code vbparity:stonecutter_recipes} channel (which get the list) and the 1.21.1 order for everyone else.</li>
 * <li>Mount saddle and armour slots: native HorseInventoryMenu shows the saddle slot when the mount can use the slot and
 * is in {@code #minecraft:can_equip_saddle}, and the armour slot when it can use the body slot and is in
 * {@code #minecraft:can_wear_horse_armor} (or is a llama).</li>
 * </ul>
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class NativeMenus {
    private NativeMenus() {
    }

    public static final TagKey<EntityType<?>> CAN_EQUIP_SADDLE = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace("can_equip_saddle"));
    public static final TagKey<EntityType<?>> CAN_WEAR_HORSE_ARMOR = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace("can_wear_horse_armor"));

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_MENU_DATA);
    }

    // ---------------------------------------------------------------- payloads

    /** Native SmithingMenu's hasRecipeError data slot for one open menu. */
    public record SmithingError(int containerId, boolean error) implements CustomPacketPayload {
        public static final Type<SmithingError> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("vbparity", "smithing_error"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SmithingError> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SmithingError::containerId,
            ByteBufCodecs.BOOL, SmithingError::error,
            SmithingError::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** One entry of native's synchronized stonecutter recipe list (SelectableRecipe.SingleInputEntry). */
    public record StonecutterEntry(ResourceLocation id, Ingredient input, ItemStack result) {
        public static final StreamCodec<RegistryFriendlyByteBuf, StonecutterEntry> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, StonecutterEntry::id,
            Ingredient.CONTENTS_STREAM_CODEC, StonecutterEntry::input,
            ItemStack.STREAM_CODEC, StonecutterEntry::result,
            StonecutterEntry::new);
    }

    /** Native ClientboundUpdateRecipesPacket's stonecutterRecipes part. */
    public record StonecutterRecipes(List<StonecutterEntry> entries) implements CustomPacketPayload {
        public static final Type<StonecutterRecipes> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("vbparity", "stonecutter_recipes"));
        public static final StreamCodec<RegistryFriendlyByteBuf, StonecutterRecipes> STREAM_CODEC = StreamCodec.composite(
            StonecutterEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), StonecutterRecipes::entries,
            StonecutterRecipes::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client-side receivers; the client class installs them (no client classes are referenced here). */
    public static volatile java.util.function.Consumer<SmithingError> clientSmithingHandler = p -> {
    };

    /** The list the connected server sent (native ClientRecipeContainer stonecutter recipes); null = not an add-on server. */
    public static volatile List<RecipeHolder<StonecutterRecipe>> clientStonecutterRecipes;

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToClient(SmithingError.TYPE, SmithingError.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> clientSmithingHandler.accept(payload)));
        registrar.playToClient(StonecutterRecipes.TYPE, StonecutterRecipes.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> clientStonecutterRecipes = toHolders(payload.entries())));
    }

    // ---------------------------------------------------------------- smithing

    /** Native SmithingMenu.slotsChanged (server): all three inputs present and no result. */
    public static boolean smithingError(boolean template, boolean base, boolean addition, boolean result) {
        return template && base && addition && !result;
    }

    // ---------------------------------------------------------------- stonecutter

    /** Test hook: whether a server player gets the native list (default: it has the payload channel). */
    public static Predicate<ServerPlayer> hasStonecutterChannel = player ->
        player.connection != null && player.connection.hasChannel(StonecutterRecipes.TYPE);

    /**
     * Native RecipeManager.finalizeRecipeLoading's stonecutter list: every stonecutting recipe in recipe-id order
     * (native's recipe map is built from a TreeMap of ids), without recipes whose ingredient is empty or uses a disabled
     * item, or whose result is disabled.
     */
    public static List<RecipeHolder<StonecutterRecipe>> nativeList(RecipeManager manager, FeatureFlagSet flags) {
        {
            List<RecipeHolder<StonecutterRecipe>> all = new ArrayList<>(manager.getAllRecipesFor(RecipeType.STONECUTTING));
            all.sort(Comparator.comparing(RecipeHolder::id));
            List<RecipeHolder<StonecutterRecipe>> out = new ArrayList<>();
            for (RecipeHolder<StonecutterRecipe> holder : all) {
                StonecutterRecipe recipe = holder.value();
                Ingredient input = recipe.getIngredients().isEmpty() ? Ingredient.EMPTY : recipe.getIngredients().get(0);
                if (input.isEmpty()) {
                    continue;
                }
                boolean enabled = true;
                for (ItemStack stack : input.getItems()) {
                    if (!stack.getItem().isEnabled(flags)) {
                        enabled = false;
                        break;
                    }
                }
                ItemStack result = recipe.getResultItem(net.minecraft.core.RegistryAccess.EMPTY);
                if (enabled && result.isItemEnabled(flags)) {
                    out.add(holder);
                }
            }
            return List.copyOf(out);
        }
    }

    /** Native SingleInputSet.selectByInput: the list's recipes whose ingredient accepts the item, in list order. */
    public static List<RecipeHolder<StonecutterRecipe>> selectByInput(List<RecipeHolder<StonecutterRecipe>> list, ItemStack input) {
        List<RecipeHolder<StonecutterRecipe>> out = new ArrayList<>();
        for (RecipeHolder<StonecutterRecipe> holder : list) {
            if (!holder.value().getIngredients().isEmpty() && holder.value().getIngredients().get(0).test(input)) {
                out.add(holder);
            }
        }
        return out;
    }

    /**
     * The native recipe list for a menu's player, or null for the 1.21.1 one: a server player with the channel, or a
     * client connected to a server that sent the list.
     */
    public static List<RecipeHolder<StonecutterRecipe>> listFor(Player player, Level level) {
        if (!on() || player == null) {
            return null;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            return hasStonecutterChannel.test(serverPlayer) ? nativeList(serverPlayer.server.getRecipeManager(), level.enabledFeatures()) : null;
        }
        return level.isClientSide ? clientStonecutterRecipes : null;
    }

    private static List<RecipeHolder<StonecutterRecipe>> toHolders(List<StonecutterEntry> entries) {
        List<RecipeHolder<StonecutterRecipe>> out = new ArrayList<>(entries.size());
        for (StonecutterEntry entry : entries) {
            out.add(new RecipeHolder<>(entry.id(), new StonecutterRecipe("", entry.input(), entry.result())));
        }
        return List.copyOf(out);
    }

    static StonecutterRecipes payload(ServerPlayer player) {
        List<StonecutterEntry> entries = new ArrayList<>();
        for (RecipeHolder<StonecutterRecipe> holder : nativeList(player.server.getRecipeManager(), player.server.getWorldData().enabledFeatures())) {
            entries.add(new StonecutterEntry(holder.id(), holder.value().getIngredients().get(0),
                holder.value().getResultItem(player.registryAccess()).copy()));
        }
        return new StonecutterRecipes(entries);
    }

    /** Native sends the list with the recipes: on join and after every datapack reload. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (!on()) {
            return;
        }
        event.getRelevantPlayers().forEach(player -> {
            if (player.connection != null && player.connection.hasChannel(StonecutterRecipes.TYPE)) {
                PacketDistributor.sendToPlayer(player, payload(player));
            }
        });
    }

    // ---------------------------------------------------------------- mounts

    /** Native AbstractHorse.canUseSlot(SADDLE) (Llama: any slot) and the can_equip_saddle tag. */
    public static boolean saddleSlotActive(AbstractHorse horse) {
        boolean canUse = horse instanceof Llama || horse.isSaddleable();
        return canUse && horse.getType().is(CAN_EQUIP_SADDLE);
    }

    /** Native HorseInventoryMenu's body slot: canUseSlot(BODY) and the can_wear_horse_armor tag, or a llama. */
    public static boolean armorSlotActive(AbstractHorse horse) {
        return horse.canUseSlot(EquipmentSlot.BODY) && (horse.getType().is(CAN_WEAR_HORSE_ARMOR) || horse instanceof Llama);
    }
}
