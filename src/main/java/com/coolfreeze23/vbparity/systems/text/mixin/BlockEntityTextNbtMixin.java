package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeTextCodecs;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** SYS-28. Block-entity names ({@code CustomName}, skull {@code custom_name}, command block {@code LastOutput}) in component form. */
@Mixin(BlockEntity.class)
public abstract class BlockEntityTextNbtMixin {
    @ModifyVariable(method = {"loadWithComponents", "loadCustomOnly"}, at = @At("HEAD"), argsOnly = true)
    private CompoundTag vbp$nativeText(CompoundTag tag, CompoundTag same, HolderLookup.Provider registries) {
        return NativeTextCodecs.normalizeTextKeys(tag, registries, "CustomName", "custom_name", "LastOutput");
    }
}
