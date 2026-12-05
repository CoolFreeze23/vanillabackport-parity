package com.coolfreeze23.vbparity.fdata.behavior;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * FIN-SERVER-12. Spawn eggs of mod mobs (NeoForge DeferredSpawnEggItem, used by VanillaBackport) dispense like native
 * SpawnEggItemBehavior: a DefaultDispenseItemBehavior (click and smoke) that keeps the egg when nothing spawns. Switch
 * off: the NeoForge behaviour it wraps.
 */
public final class NativeSpawnEggDispense implements DispenseItemBehavior {
    private static final DispenseItemBehavior NATIVE = new NativeBehavior();
    private final DispenseItemBehavior original;

    public NativeSpawnEggDispense(DispenseItemBehavior original) {
        this.original = original;
    }

    @Override
    public ItemStack dispense(BlockSource source, ItemStack stack) {
        return ParityConfig.on(ParityConfig.NATIVE_SPAWN_EGG_DISPENSE) ? NATIVE.dispense(source, stack) : this.original.dispense(source, stack);
    }

    private static final class NativeBehavior extends DefaultDispenseItemBehavior {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            Direction direction = source.state().getValue(DispenserBlock.FACING);
            EntityType<?> type = ((SpawnEggItem) stack.getItem()).getType(stack);
            Entity spawned;
            try {
                spawned = type.spawn(source.level(), stack, null, source.pos().relative(direction), MobSpawnType.DISPENSER, direction != Direction.UP, false);
            } catch (Exception e) {
                DispenseItemBehavior.LOGGER.error("Error while dispensing spawn egg from dispenser at {}", source.pos(), e);
                return ItemStack.EMPTY;
            }
            if (spawned == null) {
                return stack;
            }
            stack.shrink(1);
            source.level().gameEvent(null, GameEvent.ENTITY_PLACE, source.pos());
            return stack;
        }
    }
}
