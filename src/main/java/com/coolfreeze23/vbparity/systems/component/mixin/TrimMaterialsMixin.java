package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.minecraft.world.item.armortrim.TrimMaterials;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native {@code provides_trim_material}: the smithing table takes the trim material from the component. */
@Mixin(TrimMaterials.class)
public abstract class TrimMaterialsMixin {
    @Inject(method = "getFromIngredient", at = @At("HEAD"), cancellable = true)
    private static void vbp$providesTrimMaterial(HolderLookup.Provider registries, ItemStack stack,
                                                 CallbackInfoReturnable<Optional<Holder.Reference<TrimMaterial>>> cir) {
        Holder<TrimMaterial> material = NativeComponents.get(stack, NativeComponents.PROVIDES_TRIM_MATERIAL);
        if (material instanceof Holder.Reference<TrimMaterial> reference) {
            cir.setReturnValue(Optional.of(reference));
        } else if (material != null && material.unwrapKey().isPresent()) {
            // Native delayed default (LazyHolder) or a key: resolved in the registries the smithing table passes.
            cir.setReturnValue(registries.lookupOrThrow(net.minecraft.core.registries.Registries.TRIM_MATERIAL).get(material.unwrapKey().get()));
        }
    }
}
