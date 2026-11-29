package com.coolfreeze23.vbparity.systems.component;

import com.mojang.datafixers.util.Either;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import org.jetbrains.annotations.Nullable;

/**
 * A reference to an entry of a datapack registry (trim materials) that is looked up when read, against the running
 * game's registries, like the current game's delayed default components. It saves and syncs as the entry id.
 */
public final class LazyHolder<T> implements Holder<T> {
    private final ResourceKey<T> key;

    public LazyHolder(ResourceKey<T> key) {
        this.key = key;
    }

    public ResourceKey<T> key() {
        return this.key;
    }

    @Nullable
    public Holder.Reference<T> resolve() {
        RegistryAccess access = LazyTagSet.access();
        if (access == null) {
            return null;
        }
        return access.registry(this.key.registryKey()).flatMap(r -> r.getHolder(this.key)).orElse(null);
    }

    @Override
    public T value() {
        Holder.Reference<T> resolved = this.resolve();
        if (resolved == null) {
            throw new IllegalStateException("Registry entry " + this.key + " is not loaded");
        }
        return resolved.value();
    }

    @Override
    public boolean isBound() {
        Holder.Reference<T> resolved = this.resolve();
        return resolved != null && resolved.isBound();
    }

    @Override
    public boolean is(ResourceLocation location) {
        return this.key.location().equals(location);
    }

    @Override
    public boolean is(ResourceKey<T> resourceKey) {
        return this.key.equals(resourceKey);
    }

    @Override
    public boolean is(Predicate<ResourceKey<T>> predicate) {
        return predicate.test(this.key);
    }

    @Override
    public boolean is(TagKey<T> tagKey) {
        Holder.Reference<T> resolved = this.resolve();
        return resolved != null && resolved.is(tagKey);
    }

    @Override
    public boolean is(Holder<T> holder) {
        return holder.is(this.key);
    }

    @Override
    public Stream<TagKey<T>> tags() {
        Holder.Reference<T> resolved = this.resolve();
        return resolved != null ? resolved.tags() : Stream.empty();
    }

    @Override
    public Either<ResourceKey<T>, T> unwrap() {
        return Either.left(this.key);
    }

    @Override
    public Optional<ResourceKey<T>> unwrapKey() {
        return Optional.of(this.key);
    }

    @Override
    public Holder.Kind kind() {
        return Holder.Kind.REFERENCE;
    }

    @Override
    public boolean canSerializeIn(HolderOwner<T> owner) {
        return true;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Holder<?> h && h.unwrapKey().map(this.key::equals).orElse(false);
    }

    @Override
    public int hashCode() {
        return this.key.hashCode();
    }

    @Override
    public String toString() {
        return "LazyHolder[" + this.key + "]";
    }
}
