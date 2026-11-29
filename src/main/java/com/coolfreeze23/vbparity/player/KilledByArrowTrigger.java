package com.coolfreeze23.vbparity.player;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import org.jetbrains.annotations.Nullable;

/**
 * VP-TW16: the current game's {@code minecraft:killed_by_arrow} trigger (victims, unique_entity_types and
 * fired_from_weapon), fired for every arrow with a player owner whatever the weapon. 1.21.1's killed_by_crossbow is kept
 * for the 1.21.1 advancements.
 */
public class KilledByArrowTrigger extends SimpleCriterionTrigger<KilledByArrowTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, Collection<Entity> victims, @Nullable ItemStack firedFromWeapon) {
        List<LootContext> contexts = Lists.newArrayList();
        Set<EntityType<?>> types = Sets.newHashSet();
        for (Entity victim : victims) {
            types.add(victim.getType());
            contexts.add(EntityPredicate.createContext(player, victim));
        }
        this.trigger(player, t -> t.matches(contexts, types.size(), firedFromWeapon));
    }

    public record TriggerInstance(Optional<ContextAwarePredicate> player, List<ContextAwarePredicate> victims, MinMaxBounds.Ints uniqueEntityTypes,
                                  Optional<ItemPredicate> firedFromWeapon) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                EntityPredicate.ADVANCEMENT_CODEC.listOf().optionalFieldOf("victims", List.of()).forGetter(TriggerInstance::victims),
                MinMaxBounds.Ints.CODEC.optionalFieldOf("unique_entity_types", MinMaxBounds.Ints.ANY).forGetter(TriggerInstance::uniqueEntityTypes),
                ItemPredicate.CODEC.optionalFieldOf("fired_from_weapon").forGetter(TriggerInstance::firedFromWeapon))
            .apply(i, TriggerInstance::new));

        public boolean matches(Collection<LootContext> victimContexts, int uniqueTypes, @Nullable ItemStack weapon) {
            if (this.firedFromWeapon.isPresent() && (weapon == null || !this.firedFromWeapon.get().test(weapon))) {
                return false;
            }
            if (!this.victims.isEmpty()) {
                List<LootContext> copy = Lists.newArrayList(victimContexts);
                for (ContextAwarePredicate predicate : this.victims) {
                    boolean found = false;
                    Iterator<LootContext> it = copy.iterator();
                    while (it.hasNext()) {
                        if (predicate.matches(it.next())) {
                            it.remove();
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        return false;
                    }
                }
            }
            return this.uniqueEntityTypes.matches(uniqueTypes);
        }
    }
}
