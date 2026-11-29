package com.coolfreeze23.vbparity.systems.entity;

import com.mojang.serialization.DynamicOps;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.LockCode;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Native {@code lock} (an item predicate) vs 1.21.1 {@code Lock} (the required item name). A predicate whose only part is
 * {@code components:{"minecraft:custom_name": <text>}} is the same thing as a 1.21.1 name lock and is stored that way.
 */
public final class NativeLocks {
    private static final String NAME = "minecraft:custom_name";

    private NativeLocks() {
    }

    /** The plain name if {@code lock} is a name-only predicate, else null. */
    @Nullable
    public static String nameOnly(CompoundTag lock) {
        if (lock.size() != 1 || !lock.contains("components", Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag components = lock.getCompound("components");
        if (components.size() != 1) {
            return null;
        }
        Tag name = components.contains(NAME) ? components.get(NAME) : components.get("custom_name");
        if (name instanceof StringTag s) {
            return s.getAsString();
        }
        if (name instanceof CompoundTag c && c.size() == 1 && c.contains("text", Tag.TAG_STRING)) {
            return c.getString("text");
        }
        return null;
    }

    /** The native lock written next to a 1.21.1 name lock. */
    public static CompoundTag nameLock(String name) {
        CompoundTag components = new CompoundTag();
        components.putString(NAME, name);
        CompoundTag lock = new CompoundTag();
        lock.put("components", components);
        return lock;
    }

    public static LockCode predicateLock(CompoundTag lock, LockCode fallback) {
        String name = nameOnly(lock);
        if (name != null) {
            return name.isEmpty() ? fallback : new LockCode(name);
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        DynamicOps<Tag> ops = server != null ? server.registryAccess().createSerializationContext(NbtOps.INSTANCE) : NbtOps.INSTANCE;
        ItemPredicate predicate = ItemPredicate.CODEC.parse(ops, lock).result().orElse(null);
        if (predicate == null) {
            return fallback;
        }
        // A non-empty key keeps the code from equalling NO_LOCK; unlocksWith and addToTag use the predicate instead.
        LockCode code = new LockCode("\u0000predicate");
        ((PredicateLock) (Object) code).vbp$setPredicate(predicate, lock.copy());
        return code;
    }

    /** Duck interface on LockCode. */
    public interface PredicateLock {
        @Nullable
        ItemPredicate vbp$predicate();

        void vbp$setPredicate(ItemPredicate predicate, Tag tag);
    }
}
