package com.coolfreeze23.vbparity.fcmd;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;

/**
 * FIN-SERVER-04. The current game's {@code createComponentExistencePredicate}: a data component id that is not a
 * predicate type, used after {@code ~}, tests only that the component is present ({@code Unit.CODEC}, so the value must be
 * a compound such as {@code {}}). The 1.21.1 lookup only knows sub-predicate types, so the fallback is a stand-alone
 * sub-predicate type holder under the component's id.
 */
public final class ComponentExistsPredicate {
    private ComponentExistsPredicate() {
    }

    public static Optional<Holder.Reference<ItemSubPredicate.Type<?>>> holder(HolderOwner<ItemSubPredicate.Type<?>> owner,
                                                                             Holder.Reference<DataComponentType<?>> component) {
        DataComponentType<?> type = component.value();
        ItemSubPredicate predicate = stack -> stack.has(type);
        Codec<ItemSubPredicate> codec = Unit.CODEC.xmap(unit -> predicate, p -> Unit.INSTANCE);
        ResourceKey<ItemSubPredicate.Type<?>> key = ResourceKey.create(Registries.ITEM_SUB_PREDICATE_TYPE, component.key().location());
        return Optional.of(new Ref(owner, key, new ItemSubPredicate.Type<>(codec)));
    }

    private static final class Ref extends Holder.Reference<ItemSubPredicate.Type<?>> {
        Ref(HolderOwner<ItemSubPredicate.Type<?>> owner, ResourceKey<ItemSubPredicate.Type<?>> key, ItemSubPredicate.Type<?> value) {
            super(Holder.Reference.Type.STAND_ALONE, owner, key, value);
        }
    }
}
