package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.VBParity;
import com.mojang.datafixers.util.Either;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Spliterator;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A tag holder set for a datapack registry (damage types) that is resolved when it is read, against the running game's
 * registries: the current game builds such default components lazily ({@code delayedComponent}); 1.21.1 builds item
 * defaults before any datapack registry exists. It saves and syncs as {@code #tag}, like a named set.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID)
public final class LazyTagSet<T> implements HolderSet<T> {
    @Nullable
    private static volatile RegistryAccess access;
    private final TagKey<T> tag;

    public LazyTagSet(TagKey<T> tag) {
        this.tag = tag;
    }

    @Nullable
    public static RegistryAccess access() {
        return access;
    }

    /** Set by the server on start and by the client on login (ComponentClient). */
    public static void setAccess(@Nullable RegistryAccess registryAccess) {
        access = registryAccess;
    }

    @SubscribeEvent
    static void onServerStarting(ServerAboutToStartEvent event) {
        setAccess(event.getServer().registryAccess());
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        setAccess(null);
    }

    private HolderSet<T> resolve() {
        RegistryAccess a = access;
        if (a == null) {
            return HolderSet.direct(List.of());
        }
        return a.registry(this.tag.registry()).flatMap(r -> r.getTag(this.tag)).<HolderSet<T>>map(s -> s).orElse(HolderSet.direct(List.of()));
    }

    @Override
    public Stream<Holder<T>> stream() {
        return this.resolve().stream();
    }

    @Override
    public int size() {
        return this.resolve().size();
    }

    @Override
    public Either<TagKey<T>, List<Holder<T>>> unwrap() {
        return Either.left(this.tag);
    }

    @Override
    public Optional<Holder<T>> getRandomElement(RandomSource random) {
        return this.resolve().getRandomElement(random);
    }

    @Override
    public Holder<T> get(int index) {
        return this.resolve().get(index);
    }

    @Override
    public boolean contains(Holder<T> holder) {
        return holder.is(this.tag);
    }

    @Override
    public boolean canSerializeIn(HolderOwner<T> owner) {
        return true;
    }

    @Override
    public Optional<TagKey<T>> unwrapKey() {
        return Optional.of(this.tag);
    }

    @Override
    public Iterator<Holder<T>> iterator() {
        return this.resolve().iterator();
    }

    @Override
    public Spliterator<Holder<T>> spliterator() {
        return this.resolve().spliterator();
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof LazyTagSet<?> other) {
            return other.tag.equals(this.tag);
        }
        return o instanceof HolderSet<?> set && set.unwrapKey().map(this.tag::equals).orElse(false);
    }

    @Override
    public int hashCode() {
        return this.tag.hashCode();
    }

    @Override
    public String toString() {
        return "LazyTagSet[" + this.tag + "]";
    }
}
