package com.coolfreeze23.vbparity.rem.command;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogArgument;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.commands.arguments.ResourceOrIdArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * FIN-SERVER-09 (6). Native {@code ResourceOrIdArgument}: the argument is read as an id first (native grammar
 * {@code alternative(id, value)}), and an id that names no element fails while the command is parsed with
 * {@code argument.resource_or_id.no_such_element} (id, registry). 1.21.1 reads SNBT first and reports an unknown id
 * through the codec ("Failed to get element ...", {@code argument.resource_or_id.failed_to_parse}). Inline values
 * keep the 1.21.1 path, which already matches native.
 */
public final class NativeResourceOrId {
    private NativeResourceOrId() {
    }

    /** Returned by {@link #parseId} when the 1.21.1 parser should run. */
    public static final Object NOT_HANDLED = new Object();

    public static final Dynamic2CommandExceptionType ERROR_NO_SUCH_ELEMENT = new Dynamic2CommandExceptionType(
        (id, registry) -> Component.translatableEscape("argument.resource_or_id.no_such_element", id, registry));

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_RESOURCE_OR_ID_ARGUMENTS);
    }

    /** The registry of a ResourceOrIdArgument subclass (1.21.1 keeps only the codec), or null for one this does not know. */
    @Nullable
    public static ResourceKey<? extends Registry<?>> registryOf(Object argument) {
        if (argument instanceof ResourceOrIdArgument.LootTableArgument) {
            return Registries.LOOT_TABLE;
        }
        if (argument instanceof ResourceOrIdArgument.LootModifierArgument) {
            return Registries.ITEM_MODIFIER;
        }
        if (argument instanceof ResourceOrIdArgument.LootPredicateArgument) {
            return Registries.PREDICATE;
        }
        if (argument instanceof DialogArgument) {
            return Dialog.REGISTRY;
        }
        return null;
    }

    /**
     * Reads an id that is the whole argument and returns its holder (null when the registry is missing, like both
     * versions), or {@link #NOT_HANDLED} with the cursor unchanged when the argument is not a lone id.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object parseId(Object argument, HolderLookup.Provider lookup, boolean hasRegistry, StringReader reader) throws CommandSyntaxException {
        if (!on()) {
            return NOT_HANDLED;
        }
        ResourceKey registry = registryOf(argument);
        if (registry == null) {
            return NOT_HANDLED;
        }
        int start = reader.getCursor();
        if (!reader.canRead() || !ResourceLocation.isAllowedInResourceLocation(reader.peek())) {
            return NOT_HANDLED;
        }
        ResourceLocation id;
        try {
            id = ResourceLocation.read(reader);
        } catch (CommandSyntaxException e) {
            reader.setCursor(start);
            return NOT_HANDLED;
        }
        if (reader.canRead() && reader.peek() != ' ') {
            reader.setCursor(start);
            return NOT_HANDLED;
        }
        if (!hasRegistry) {
            return null;
        }
        Optional<HolderLookup.RegistryLookup<Object>> registryLookup = lookup.lookup(registry);
        if (registryLookup.isEmpty()) {
            return null;
        }
        ResourceKey<Object> key = ResourceKey.create(registry, id);
        Optional<? extends Holder<Object>> holder = registryLookup.get().get(key);
        if (holder.isEmpty()) {
            throw ERROR_NO_SUCH_ELEMENT.createWithContext(reader, id, registry.location());
        }
        return holder.get();
    }
}
