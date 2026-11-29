package com.coolfreeze23.vbparity.systems.component.type;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Native cooldown groups ({@code use_cooldown.cooldown_group}). Natively every cooldown is keyed by a group, which is the
 * item id unless the stack names another one. 1.21.1 keys cooldowns by item, which is the same thing for every stack
 * without a group; stacks with a group are tracked here, per player, on both sides (the server sends each grouped
 * cooldown to its player, as the native cooldown packet carries the group), so the client draws the overlay and does
 * not predict a use the server refuses.
 */
public final class CooldownGroups {
    private record Span(int start, int end) {
    }

    private static final Map<Player, Map<ResourceLocation, Span>> GROUPS = new WeakHashMap<>();

    public static final CustomPacketPayload.Type<GroupCooldown> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "cooldown_group"));

    public record GroupCooldown(ResourceLocation group, int ticks) implements CustomPacketPayload {
        public static final StreamCodec<RegistryFriendlyByteBuf, GroupCooldown> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, GroupCooldown::group, ByteBufCodecs.VAR_INT, GroupCooldown::ticks, GroupCooldown::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private CooldownGroups() {
    }

    @Nullable
    public static ResourceLocation group(ItemStack stack) {
        SimpleComponents.UseCooldown cooldown = NativeComponents.get(stack, NativeComponents.USE_COOLDOWN);
        return cooldown != null ? cooldown.cooldownGroup().orElse(null) : null;
    }

    public static void addCooldown(Player player, ItemStack stack, int ticks) {
        ResourceLocation group = group(stack);
        if (group == null) {
            player.getCooldowns().addCooldown(stack.getItem(), ticks);
            return;
        }
        put(player, group, ticks);
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null && serverPlayer.connection.hasChannel(TYPE.id())) {
            PacketDistributor.sendToPlayer(serverPlayer, new GroupCooldown(group, ticks));
        }
    }

    public static void put(Player player, ResourceLocation group, int ticks) {
        synchronized (GROUPS) {
            Map<ResourceLocation, Span> map = GROUPS.computeIfAbsent(player, p -> new HashMap<>());
            if (ticks <= 0) {
                map.remove(group);
            } else {
                map.put(group, new Span(player.tickCount, player.tickCount + ticks));
            }
        }
    }

    public static boolean isOnCooldown(Player player, ItemStack stack) {
        ResourceLocation group = group(stack);
        if (group == null) {
            return player.getCooldowns().isOnCooldown(stack.getItem());
        }
        return percent(player, group, 0.0F) > 0.0F;
    }

    /** Native {@code ItemCooldowns.getCooldownPercent} for the stack's group; the item's cooldown when it has none. */
    public static float percent(Player player, ItemStack stack, float partialTick) {
        ResourceLocation group = group(stack);
        return group == null ? player.getCooldowns().getCooldownPercent(stack.getItem(), partialTick) : percent(player, group, partialTick);
    }

    private static float percent(Player player, ResourceLocation group, float partialTick) {
        synchronized (GROUPS) {
            Map<ResourceLocation, Span> map = GROUPS.get(player);
            Span span = map != null ? map.get(group) : null;
            if (span == null) {
                return 0.0F;
            }
            float total = span.end - span.start;
            float remaining = span.end - (player.tickCount + partialTick);
            return remaining <= 0.0F ? 0.0F : Mth.clamp(remaining / total, 0.0F, 1.0F);
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Network {
        private Network() {
        }

        @SubscribeEvent
        public static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional().playToClient(TYPE, GroupCooldown.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> put(context.player(), payload.group(), payload.ticks())));
        }
    }
}
