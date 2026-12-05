package com.coolfreeze23.vbparity.lmobs;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/** A resource manager over a few in-memory JSON files, for loading one registry from test data. */
final class MapResourceManager implements ResourceManager {
    private final PackResources pack;
    private final Map<ResourceLocation, String> files = new LinkedHashMap<>();

    MapResourceManager(PackResources pack) {
        this.pack = pack;
    }

    MapResourceManager add(ResourceLocation path, String json) {
        this.files.put(path, json);
        return this;
    }

    private Resource resource(String json) {
        return new Resource(this.pack, () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    public Set<String> getNamespaces() {
        return this.files.keySet().stream().map(ResourceLocation::getNamespace).collect(Collectors.toSet());
    }

    @Override
    public List<Resource> getResourceStack(ResourceLocation location) {
        String json = this.files.get(location);
        return json == null ? List.of() : List.of(this.resource(json));
    }

    @Override
    public Map<ResourceLocation, Resource> listResources(String path, Predicate<ResourceLocation> filter) {
        Map<ResourceLocation, Resource> out = new LinkedHashMap<>();
        this.files.forEach((id, json) -> {
            if (id.getPath().startsWith(path + "/") && filter.test(id)) {
                out.put(id, this.resource(json));
            }
        });
        return out;
    }

    @Override
    public Map<ResourceLocation, List<Resource>> listResourceStacks(String path, Predicate<ResourceLocation> filter) {
        Map<ResourceLocation, List<Resource>> out = new LinkedHashMap<>();
        this.listResources(path, filter).forEach((id, resource) -> out.put(id, List.of(resource)));
        return out;
    }

    @Override
    public Stream<PackResources> listPacks() {
        return Stream.of(this.pack);
    }

    @Override
    public Optional<Resource> getResource(ResourceLocation location) {
        return this.getResourceStack(location).stream().findFirst();
    }
}
