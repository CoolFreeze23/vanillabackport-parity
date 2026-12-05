package com.coolfreeze23.vbparity.ldata.slots;

import com.coolfreeze23.vbparity.VBParity;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * DATA-L01: native {@code minecraft:slots} loot entry (native {@code SlotLoot}): drops a copy of every non-empty item its
 * {@code slot_source} provides, each through the entry's functions. Registered under {@code minecraft:slots} only if no
 * other mod holds the id. Vanilla tables do not use it; datapacks do.
 */
public class SlotLoot extends LootPoolSingletonContainer {
    public static final MapCodec<SlotLoot> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SlotSources.CODEC.fieldOf("slot_source").forGetter(t -> t.slotSource))
        .and(singletonFields(i)).apply(i, SlotLoot::new));
    public static final LootPoolEntryType TYPE = new LootPoolEntryType(MAP_CODEC);
    private final SlotSource slotSource;

    private SlotLoot(SlotSource slotSource, int weight, int quality, List<LootItemCondition> conditions, List<LootItemFunction> functions) {
        super(weight, quality, conditions, functions);
        this.slotSource = slotSource;
    }

    @Override
    public LootPoolEntryType getType() {
        return TYPE;
    }

    @Override
    protected void createItemStack(Consumer<ItemStack> output, LootContext context) {
        this.slotSource.provide(context).itemCopies().filter(stack -> !stack.isEmpty()).forEach(output);
    }

    @Override
    public void validate(ValidationContext context) {
        super.validate(context);
        this.slotSource.validate(context.forChild("slot_source"));
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        static void onRegister(RegisterEvent event) {
            event.register(Registries.LOOT_POOL_ENTRY_TYPE, helper -> {
                ResourceLocation id = ResourceLocation.withDefaultNamespace("slots");
                if (!BuiltInRegistries.LOOT_POOL_ENTRY_TYPE.containsKey(id)) {
                    helper.register(id, TYPE);
                }
            });
        }
    }
}
