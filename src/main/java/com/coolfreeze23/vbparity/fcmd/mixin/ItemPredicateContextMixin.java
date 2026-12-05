package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.ComponentExistsPredicate;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-04: an unknown predicate id after {@code ~} falls back to a presence test of the data component with that id. */
@Mixin(targets = "net.minecraft.commands.arguments.item.ItemPredicateArgument$Context")
public abstract class ItemPredicateContextMixin {
    @Shadow
    @Final
    private HolderLookup.RegistryLookup<DataComponentType<?>> components;

    @WrapOperation(method = "lookupPredicateType(Lcom/mojang/brigadier/ImmutableStringReader;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/commands/arguments/item/ItemPredicateArgument$PredicateWrapper;", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/HolderLookup$RegistryLookup;get(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;"))
    private Optional<Holder.Reference<ItemSubPredicate.Type<?>>> vbp$componentExists(HolderLookup.RegistryLookup<ItemSubPredicate.Type<?>> predicates,
                                                                                    ResourceKey<ItemSubPredicate.Type<?>> key,
                                                                                    Operation<Optional<Holder.Reference<ItemSubPredicate.Type<?>>>> original) {
        Optional<Holder.Reference<ItemSubPredicate.Type<?>>> found = original.call(predicates, key);
        if (found.isPresent() || !ParityConfig.on(ParityConfig.NATIVE_ITEM_PREDICATE_ARGUMENT)) {
            return found;
        }
        Optional<Holder.Reference<DataComponentType<?>>> component = this.components.get(ResourceKey.create(Registries.DATA_COMPONENT_TYPE, key.location()));
        return component.isPresent() ? ComponentExistsPredicate.holder(predicates, component.get()) : found;
    }
}
