package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerPattern;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native loom: {@code provides_banner_patterns} gives the selectable patterns, and the dye's {@code dye} its colour. */
@Mixin(LoomMenu.class)
public abstract class LoomComponentsMixin {
    @Shadow
    @Final
    private Slot dyeSlot;

    @Inject(method = "getSelectablePatterns(Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void vbp$providedPatterns(ItemStack stack, CallbackInfoReturnable<List<Holder<BannerPattern>>> cir) {
        if (!stack.isEmpty()) {
            var provided = NativeComponents.get(stack, NativeComponents.PROVIDES_BANNER_PATTERNS);
            if (provided != null) {
                cir.setReturnValue(ImmutableList.copyOf(provided.patterns()));
            }
        }
    }

    @WrapOperation(method = "setupResultSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DyeItem;getDyeColor()Lnet/minecraft/world/item/DyeColor;"))
    private DyeColor vbp$dyeComponent(DyeItem item, Operation<DyeColor> original) {
        DyeColor dye = NativeComponents.get(this.dyeSlot.getItem(), NativeComponents.DYE);
        return dye != null ? dye : original.call(item);
    }
}
