package com.coolfreeze23.vbparity.ldata;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * DATA-R01 {@code show_notification}: in the current game every recipe type with common info (shaped, shapeless,
 * cooking, stonecutting, smithing, transmute, dye, imbue) carries {@code show_notification}, and the client shows the
 * unlock toast only when it is true. 1.21.1 reads it for shaped recipes only and its recipe stream codecs carry it for no
 * other type. The server collects the ids whose JSON says {@code false} while recipes load, and sends them to clients
 * with this mod in an optional {@code vbparity:recipe_notifications} payload on join and on every datapack sync; the
 * client skips the unlock toast for those ids ({@code RecipeToastQuietMixin}). Clients without the channel keep 1.21.1.
 */
public final class RecipeNotifications {
    /** Client: ids whose unlock shows no toast, from the last payload. */
    private static volatile Set<ResourceLocation> clientQuiet = Set.of();

    private RecipeNotifications() {
    }

    /** Implemented by {@code RecipeManager} ({@code RecipeManagerNotificationsMixin}). */
    public interface Holder {
        Set<ResourceLocation> vbp$quietRecipes();

        void vbp$setQuietRecipes(Set<ResourceLocation> ids);
    }

    public record Payload(List<ResourceLocation> quiet) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "recipe_notifications"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC =
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()).map(Payload::new, Payload::quiet);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The ids of the recipe files that set {@code show_notification} to false. */
    public static Set<ResourceLocation> collect(Map<ResourceLocation, JsonElement> recipes) {
        Set<ResourceLocation> quiet = new HashSet<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : recipes.entrySet()) {
            if (entry.getValue() instanceof JsonObject json && json.get("show_notification") instanceof JsonPrimitive value
                && value.isBoolean() && !value.getAsBoolean()) {
                quiet.add(entry.getKey());
            }
        }
        return Set.copyOf(quiet);
    }

    /** What the server tells a client: the quiet ids of its recipe manager, none while the switch is off. */
    public static Payload payload(RecipeManager manager) {
        if (!ParityConfig.on(ParityConfig.NATIVE_RECIPE_NOTIFICATIONS) || !(manager instanceof Holder holder)) {
            return new Payload(List.of());
        }
        List<ResourceLocation> ids = new ArrayList<>(holder.vbp$quietRecipes());
        ids.sort(null);
        return new Payload(List.copyOf(ids));
    }

    /** Sends the quiet ids to a player whose client has the channel. */
    public static void send(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(Payload.TYPE)) {
            player.connection.send(payload(player.server.getRecipeManager()));
        }
    }

    /** Client side of the payload. */
    public static void receive(Payload payload) {
        clientQuiet = Set.copyOf(payload.quiet());
    }

    public static void clearClient() {
        clientQuiet = Set.of();
    }

    /** Client: whether the unlock toast of this recipe is suppressed (native {@code showNotification() == false}). */
    public static boolean suppressed(ResourceLocation id) {
        return clientQuiet.contains(id);
    }
}
