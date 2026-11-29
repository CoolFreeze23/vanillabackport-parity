package com.coolfreeze23.vbparity.systems.core;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.mixin.DistanceManagerAccessor;
import com.coolfreeze23.vbparity.systems.core.mixin.TicketAccessor;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-03: the current game saves portal tickets (TicketType flag persist) with their remaining time and restores them
 * when the world loads. 1.21.1 keeps them in memory only. This saved data ({@code data/vbparity_portal_tickets.dat} per
 * dimension) holds every live portal ticket: chunk, ticket level, the portal block position and the ticks left.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID)
public final class PortalTickets extends SavedData {
    public static final String ID = "vbparity_portal_tickets";

    public record Entry(long chunk, int level, BlockPos portal, long ticksLeft) {
    }

    @Nullable
    private ServerLevel level;
    private List<Entry> loaded = new ArrayList<>();
    @Nullable
    private List<Entry> closing;

    public static SavedData.Factory<PortalTickets> factory() {
        return new SavedData.Factory<>(PortalTickets::new, PortalTickets::load, null);
    }

    private static PortalTickets load(CompoundTag tag, HolderLookup.Provider registries) {
        PortalTickets data = new PortalTickets();
        data.loaded = read(tag);
        return data;
    }

    public static List<Entry> read(CompoundTag tag) {
        List<Entry> out = new ArrayList<>();
        ListTag list = tag.getList("tickets", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            out.add(new Entry(e.getLong("chunk"), e.getInt("level"), BlockPos.of(e.getLong("portal")), e.getLong("ticks_left")));
        }
        return out;
    }

    public static CompoundTag write(List<Entry> entries, CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            CompoundTag e = new CompoundTag();
            e.putLong("chunk", entry.chunk());
            e.putInt("level", entry.level());
            e.putLong("portal", entry.portal().asLong());
            e.putLong("ticks_left", entry.ticksLeft());
            list.add(e);
        }
        tag.put("tickets", list);
        return tag;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        List<Entry> entries = this.closing != null ? this.closing : this.level != null ? capture(this.level) : this.loaded;
        return write(entries, tag);
    }

    @Override
    public boolean isDirty() {
        // The tickets are read live when saving, so every save writes them.
        return this.level != null && com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_PERSISTENT_PORTAL_TICKETS) || super.isDirty();
    }

    /** Every live portal ticket of the level with its remaining ticks. */
    public static List<Entry> capture(ServerLevel level) {
        DistanceManager manager = ChunkActivity.distanceManager(level);
        DistanceManagerAccessor accessor = (DistanceManagerAccessor) manager;
        long now = accessor.vbp$ticketTickCounter();
        List<Entry> out = new ArrayList<>();
        for (Long2ObjectMap.Entry<SortedArraySet<Ticket<?>>> entry : accessor.vbp$tickets().long2ObjectEntrySet()) {
            for (Ticket<?> ticket : entry.getValue()) {
                if (ticket.getType() == TicketType.PORTAL) {
                    TicketAccessor t = (TicketAccessor) (Object) ticket;
                    long left = TicketType.PORTAL.timeout() - (now - t.vbp$createdTick());
                    if (left >= 0L) {
                        out.add(new Entry(entry.getLongKey(), ticket.getTicketLevel(), (BlockPos) t.vbp$key(), left));
                    }
                }
            }
        }
        return out;
    }

    /** Re-adds saved portal tickets with their remaining ticks. */
    public static void restore(ServerLevel level, List<Entry> entries) {
        DistanceManager manager = ChunkActivity.distanceManager(level);
        DistanceManagerAccessor accessor = (DistanceManagerAccessor) manager;
        for (Entry entry : entries) {
            ChunkPos pos = new ChunkPos(entry.chunk());
            manager.addTicket(TicketType.PORTAL, pos, entry.level(), entry.portal());
            long now = accessor.vbp$ticketTickCounter();
            SortedArraySet<Ticket<?>> set = accessor.vbp$tickets().get(entry.chunk());
            if (set == null) {
                continue;
            }
            for (Ticket<?> ticket : set) {
                TicketAccessor t = (TicketAccessor) (Object) ticket;
                if (ticket.getType() == TicketType.PORTAL && ticket.getTicketLevel() == entry.level() && entry.portal().equals(t.vbp$key())) {
                    t.vbp$setCreatedTick(now - (TicketType.PORTAL.timeout() - entry.ticksLeft()));
                }
            }
        }
    }

    public static PortalTickets get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(factory(), ID);
    }

    /** Called before the server removes tickets on shutdown, so the final save still has them. */
    public static void beforeClosing(ServerLevel level) {
        if (!com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_PERSISTENT_PORTAL_TICKETS)) {
            return;
        }
        PortalTickets data = get(level);
        if (data.closing == null) {
            data.closing = capture(level);
        }
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_PERSISTENT_PORTAL_TICKETS)) {
            return;
        }
        PortalTickets data = get(level);
        data.level = level;
        if (!data.loaded.isEmpty()) {
            restore(level, data.loaded);
            VBParity.LOG.debug("Restored {} portal tickets in {}", data.loaded.size(), level.dimension().location());
            data.loaded = new ArrayList<>();
        }
    }
}
