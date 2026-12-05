package com.coolfreeze23.vbparity.fformats.format;

import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The arguments of the current game's ItemModel.update: the stack, display context, level, owner and seed. The owner is
 * native's ItemOwner (any entity: a living holder, an item frame or a dropped item); {@link #living} is its
 * asLivingEntity().
 */
public final class Ctx {
    public final ItemStack stack;
    public final ItemDisplayContext context;
    @Nullable public final Level level;
    @Nullable public final Entity owner;
    @Nullable public final LivingEntity living;
    public final int seed;
    /** Resolves the definition of another stack (bundle/selected_item); null when there is none. */
    @Nullable public final DefinitionLookup lookup;

    public Ctx(ItemStack stack, ItemDisplayContext context, @Nullable Level level, @Nullable Entity owner, int seed,
               @Nullable DefinitionLookup lookup) {
        this.stack = stack;
        this.context = context;
        this.level = level;
        this.owner = owner;
        this.living = owner instanceof LivingEntity l ? l : null;
        this.seed = seed;
        this.lookup = lookup;
    }

    public Ctx withStack(ItemStack other) {
        return new Ctx(other, this.context, this.level, this.owner, this.seed, this.lookup);
    }

    @FunctionalInterface
    public interface DefinitionLookup {
        @Nullable
        ItemDefinition find(ItemStack stack);
    }
}
