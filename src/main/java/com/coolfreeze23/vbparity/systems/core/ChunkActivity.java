package com.coolfreeze23.vbparity.systems.core;

import com.coolfreeze23.vbparity.systems.core.mixin.DistanceManagerAccessor;
import com.coolfreeze23.vbparity.systems.core.mixin.TicketAccessor;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.function.LongPredicate;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;

/**
 * SYS-02 and SYS-03 (countdown part): the current game's ticket flags on the 1.21.1 ticket types.
 * <ul>
 * <li>keep-dimension-active (flag 8): player, forced, portal and ender pearl tickets; not dragon, start, post-teleport or unknown;</li>
 * <li>can-expire-if-unloaded (flag 16): only unknown. Every other ticket with a timeout counts down only while its chunk
 * has no holder or the holder is ready for saving (native {@code TicketStorage.canTicketExpire}).</li>
 * </ul>
 */
public final class ChunkActivity {
    private ChunkActivity() {
    }

    public static DistanceManager distanceManager(ServerLevel level) {
        return level.getChunkSource().chunkMap.getDistanceManager();
    }

    /** Native {@code TicketType.shouldKeepDimensionActive()} for a 1.21.1 ticket type. */
    public static boolean keepsDimensionActive(TicketType<?> type) {
        return type == TicketType.PLAYER || type == TicketType.FORCED || type == TicketType.PORTAL || "ender_pearl".equals(type.toString());
    }

    /**
     * Native {@code ServerChunkCache.hasActiveTickets()}. A player's keep-active ticket is native {@code PLAYER_SIMULATION},
     * which exists exactly while the player is in the chunk map and not skipped (ticketless spectators are skipped); the
     * 1.21.1 loading {@code PLAYER} tickets (native {@code PLAYER_LOADING}, no keep-active flag) linger a few ticks after the
     * player left, so they are not counted (ENG-A04).
     */
    public static boolean hasActiveTickets(ServerLevel level) {
        net.minecraft.server.level.PlayerMap players = ((com.coolfreeze23.vbparity.engine.mixin.ChunkMapPlayersAccessor) level.getChunkSource().chunkMap).vbp$playerMap();
        for (net.minecraft.server.level.ServerPlayer player : players.getAllPlayers()) {
            if (!players.ignored(player)) {
                return true;
            }
        }
        Long2ObjectOpenHashMap<SortedArraySet<Ticket<?>>> tickets = ((DistanceManagerAccessor) distanceManager(level)).vbp$tickets();
        for (Long2ObjectMap.Entry<SortedArraySet<Ticket<?>>> entry : tickets.long2ObjectEntrySet()) {
            for (Ticket<?> ticket : entry.getValue()) {
                if (ticket.getType() != TicketType.PLAYER && keepsDimensionActive(ticket.getType())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Runs before 1.21.1's {@code purgeStaleTickets} advances its counter: a timed ticket that natively may not expire this
     * tick (its chunk holder exists and is not ready for saving) is moved one tick later, so its age does not grow.
     *
     * @param busy true for a chunk whose holder exists and is not ready for saving
     */
    public static void pauseCountdowns(Long2ObjectOpenHashMap<SortedArraySet<Ticket<?>>> tickets, LongPredicate busy) {
        for (Long2ObjectMap.Entry<SortedArraySet<Ticket<?>>> entry : tickets.long2ObjectEntrySet()) {
            boolean checked = false;
            boolean paused = false;
            for (Ticket<?> ticket : entry.getValue()) {
                TicketType<?> type = ticket.getType();
                if (type.timeout() == 0L || type == TicketType.UNKNOWN) {
                    continue;
                }
                if (!checked) {
                    paused = busy.test(entry.getLongKey());
                    checked = true;
                }
                if (paused) {
                    TicketAccessor accessor = (TicketAccessor) (Object) ticket;
                    accessor.vbp$setCreatedTick(accessor.vbp$createdTick() + 1L);
                }
            }
        }
    }
}
